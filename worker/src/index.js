/**
 * My Style API - Cloudflare Worker
 *
 * POST /  (multipart/form-data)
 *   image   : binary image (jpeg / png / webp)
 *   prompt  : final style prompt (string)
 *   model   : "4b" (default) or "9b"
 *   width   : optional output width  (256-1920)
 *   height  : optional output height (256-1920)
 *   seed    : optional integer seed
 *
 * Returns the generated image as binary (image/jpeg or image/png).
 * Errors are JSON: { "ok": false, "code": "...", "message": "..." }
 *
 * Uses only Cloudflare Workers AI free models:
 *   @cf/black-forest-labs/flux-2-klein-4b  (default, fast)
 *   @cf/black-forest-labs/flux-2-klein-9b  (best quality)
 *
 * GET /health, GET /usage
 */

const MODEL_9B = "@cf/black-forest-labs/flux-2-klein-9b";
const MODEL_4B = "@cf/black-forest-labs/flux-2-klein-4b";

const MAX_IMAGE_BYTES = 6 * 1024 * 1024;
const MAX_PROMPT_CHARS = 4000;
const AI_TIMEOUT_MS = 55000;

// Rate limit per IP: 20 generations per 10 minutes.
const RATE_LIMIT_MAX = 20;
const RATE_LIMIT_WINDOW_SEC = 600;

const HEADER_NAME = "x-my-style-key";

// Free Workers AI allocation: 10,000 neurons per account per UTC day.
const NEURON_LIMIT = 10000;
const USAGE_CACHE_SEC = 60;

/** Next daily reset: 00:00 UTC of the next day (epoch ms). */
function nextResetMs(nowMs = Date.now()) {
  const d = new Date(nowMs);
  return Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate() + 1, 0, 0, 0);
}

function utcHHMM(ms) {
  const d = new Date(ms);
  return `${String(d.getUTCHours()).padStart(2, "0")}:${String(d.getUTCMinutes()).padStart(2, "0")}`;
}

function json(status, body, extraHeaders = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      ...extraHeaders,
    },
  });
}

function fail(status, code, message, extraHeaders = {}, extra = {}) {
  return json(status, { ok: false, code, message, ...extra }, extraHeaders);
}

function timingSafeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  const enc = new TextEncoder();
  const x = enc.encode(a);
  const y = enc.encode(b);
  if (x.length !== y.length) return false;
  let diff = 0;
  for (let i = 0; i < x.length; i++) diff |= x[i] ^ y[i];
  return diff === 0;
}

function detectImageType(bytes) {
  if (!bytes || bytes.length < 12) return null;
  if (bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) return "image/jpeg";
  if (
    bytes[0] === 0x89 && bytes[1] === 0x50 && bytes[2] === 0x4e && bytes[3] === 0x47 &&
    bytes[4] === 0x0d && bytes[5] === 0x0a && bytes[6] === 0x1a && bytes[7] === 0x0a
  ) return "image/png";
  if (
    bytes[0] === 0x52 && bytes[1] === 0x49 && bytes[2] === 0x46 && bytes[3] === 0x46 &&
    bytes[8] === 0x57 && bytes[9] === 0x45 && bytes[10] === 0x42 && bytes[11] === 0x50
  ) return "image/webp";
  return null;
}

/** Per-IP fixed window rate limit backed by the Workers Cache API. */
async function checkRateLimit(request) {
  const ip = request.headers.get("cf-connecting-ip") || "unknown";
  const key = `https://my-style-rate-limit.internal/v1/${encodeURIComponent(ip)}`;
  const cache = caches.default;
  const now = Math.floor(Date.now() / 1000);

  let count = 0;
  let resetAt = now + RATE_LIMIT_WINDOW_SEC;
  try {
    const hit = await cache.match(key);
    if (hit) {
      const data = await hit.json();
      if (data && typeof data.resetAt === "number" && data.resetAt > now) {
        count = Number(data.count) || 0;
        resetAt = data.resetAt;
      }
    }
  } catch (_) {
    // Cache read failure never blocks a request.
  }

  count += 1;
  if (count > RATE_LIMIT_MAX) {
    const retryAfter = Math.max(1, resetAt - now);
    return { ok: false, retryAfter };
  }

  try {
    const ttl = Math.max(1, resetAt - now);
    await cache.put(
      key,
      new Response(JSON.stringify({ count, resetAt }), {
        headers: {
          "content-type": "application/json",
          "cache-control": `public, max-age=${ttl}`,
        },
      })
    );
  } catch (_) {
    // Cache write failure never blocks a request.
  }
  return { ok: true };
}

function classifyError(err, modelChoice = "4b", nowMs = Date.now()) {
  const status = Number(err && (err.status || err.statusCode || err.code)) || 0;
  const raw = String((err && (err.message || err.error || err)) || "Unknown model error");
  const msg = raw.slice(0, 500);
  const low = msg.toLowerCase();

  if (
    status === 429 || low.includes("quota") || low.includes("rate limit") ||
    low.includes("too many requests") || low.includes("daily") ||
    low.includes("allocation") || low.includes("credits") || low.includes("neurons")
  ) {
    const resetMs = nextResetMs(nowMs);
    const hhmm = utcHHMM(resetMs);
    const message = modelChoice === "9b"
      ? `Daily AI limit reached. Retry after ${hhmm} UTC, or switch to Klein 4B Fast.`
      : `Daily AI limit reached. Retry after ${hhmm} UTC.`;
    return {
      status: 429,
      code: "QUOTA_EXCEEDED",
      message,
      extra: { resetAt: new Date(resetMs).toISOString(), resetAtMs: resetMs },
    };
  }
  if (
    status === 408 || status === 504 || low.includes("timeout") || low.includes("timed out") ||
    low.includes("abort") || low.includes("deadline")
  ) {
    return { status: 504, code: "TIMEOUT", message: "The model took too long to answer. Try again." };
  }
  if (
    low.includes("image") || low.includes("decode") || low.includes("invalid") ||
    low.includes("unsupported") || low.includes("pixel") || low.includes("dimension") ||
    low.includes("corrupt") || low.includes("too large") || low.includes("payload")
  ) {
    return { status: 422, code: "INVALID_IMAGE", message: "The model rejected the input image. Try a smaller image." };
  }
  if (status === 400 || status === 401 || status === 403 || status === 404) {
    return { status: 502, code: "MODEL_ERROR", message: `Model error: ${msg}` };
  }
  return { status: 502, code: "MODEL_ERROR", message: `Model error: ${msg}` };
}

function outputBytes(image) {
  // Workers AI returns { image: "<base64>" } (occasionally with a data URL prefix).
  if (typeof image !== "string" || image.length === 0) return null;
  const b64 = image.startsWith("data:") ? image.slice(image.indexOf(",") + 1) : image;
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

async function handleGenerate(request, env) {
  // 1. Hidden app header check.
  const provided = request.headers.get(HEADER_NAME) || "";
  if (!env.APP_HEADER || !timingSafeEqual(provided, env.APP_HEADER)) {
    return fail(401, "UNAUTHORIZED", "Not allowed.");
  }

  // 2. Rate limit per IP.
  const rl = await checkRateLimit(request);
  if (!rl.ok) {
    return fail(429, "RATE_LIMITED", "Too many requests. Please wait and try again.", {
      "retry-after": String(rl.retryAfter),
    });
  }

  // 3. Parse multipart form.
  let form;
  try {
    form = await request.formData();
  } catch (_) {
    return fail(400, "BAD_REQUEST", "Expected multipart form data with image and prompt.");
  }

  const promptRaw = form.get("prompt");
  const prompt = typeof promptRaw === "string" ? promptRaw.trim() : "";
  if (prompt.length < 2) return fail(400, "BAD_REQUEST", "Prompt is required.");
  if (prompt.length > MAX_PROMPT_CHARS) return fail(400, "BAD_REQUEST", "Prompt is too long.");

  const modelChoice = String(form.get("model") || "4b").toLowerCase().trim();
  let model;
  if (modelChoice === "9b" || modelChoice === MODEL_9B) model = MODEL_9B;
  else if (modelChoice === "4b" || modelChoice === MODEL_4B) model = MODEL_4B;
  else return fail(400, "BAD_REQUEST", "Unknown model. Use 9b or 4b.");

  const imageEntry = form.get("image");
  if (!imageEntry || typeof imageEntry === "string") {
    return fail(400, "INVALID_IMAGE", "An image file is required in the 'image' field.");
  }
  if (imageEntry.size === 0) return fail(400, "INVALID_IMAGE", "The image is empty.");
  if (imageEntry.size > MAX_IMAGE_BYTES) {
    return fail(413, "INVALID_IMAGE", "The image is too large. Use an image under 6 MB.");
  }
  let bytes;
  try {
    bytes = new Uint8Array(await imageEntry.arrayBuffer());
  } catch (_) {
    return fail(400, "INVALID_IMAGE", "Could not read the image.");
  }
  const mime = detectImageType(bytes);
  if (!mime) {
    return fail(415, "INVALID_IMAGE", "Unsupported image. Use JPG, PNG or WebP.");
  }

  const clamp = (v, lo, hi, dflt) => {
    const n = Number.parseInt(String(v ?? ""), 10);
    if (!Number.isFinite(n)) return dflt;
    return Math.min(hi, Math.max(lo, n));
  };
  const width = clamp(form.get("width"), 256, 1920, 1024);
  const height = clamp(form.get("height"), 256, 1920, 1024);
  const seedRaw = form.get("seed");
  const seed = seedRaw !== null && seedRaw !== "" && Number.isFinite(Number(seedRaw))
    ? Math.trunc(Number(seedRaw)) % 2147483647
    : Math.floor(Math.random() * 2147483647);

  // 4. Build the FLUX.2 Klein multipart payload (per Cloudflare docs).
  const aiForm = new FormData();
  aiForm.append("prompt", prompt);
  aiForm.append("input_image_0", new File([bytes], mime === "image/png" ? "input.png" : mime === "image/webp" ? "input.webp" : "input.jpg", { type: mime }));
  aiForm.append("width", String(width));
  aiForm.append("height", String(height));
  aiForm.append("seed", String(seed));

  const serialized = new Response(aiForm);
  const body = serialized.body;
  const contentType = serialized.headers.get("content-type");

  // 5. Call Workers AI with a hard timeout.
  let timer;
  let result;
  try {
    const timeout = new Promise((_, reject) => {
      timer = setTimeout(() => reject(Object.assign(new Error("Model timed out"), { status: 504 })), AI_TIMEOUT_MS);
    });
    result = await Promise.race([
      env.AI.run(model, { multipart: { body, contentType } }),
      timeout,
    ]);
  } catch (err) {
    const mapped = classifyError(err, modelChoice);
    return fail(mapped.status, mapped.code, mapped.message, {}, mapped.extra || {});
  } finally {
    clearTimeout(timer);
  }

  // 6. Return the generated image binary.
  const out = outputBytes(result && result.image);
  if (!out || out.length === 0) {
    return fail(502, "MODEL_ERROR", "The model returned no image.");
  }
  const outMime = detectImageType(out) || "image/jpeg";
  return new Response(out, {
    status: 200,
    headers: {
      "content-type": outMime,
      "cache-control": "no-store",
      "x-my-style-model": model,
      "x-my-style-seed": String(seed),
    },
  });
}

/** Reads today's neuron usage (UTC day) from the Cloudflare GraphQL analytics API. */
async function handleUsage(request, env) {
  const provided = request.headers.get(HEADER_NAME) || "";
  if (!env.APP_HEADER || !timingSafeEqual(provided, env.APP_HEADER)) {
    return fail(401, "UNAUTHORIZED", "Not allowed.");
  }

  const nowMs = Date.now();
  const resetAtMs = nextResetMs(nowMs);
  const today = new Date(nowMs).toISOString().slice(0, 10);
  let used = null;

  if (env.CF_ANALYTICS_TOKEN && env.CF_ACCOUNT_ID) {
    const cache = caches.default;
    const cacheKey = `https://my-style-usage.internal/v1/${today}`;
    try {
      const hit = await cache.match(cacheKey);
      if (hit) {
        const data = await hit.json();
        if (data && typeof data.used === "number") used = data.used;
      }
    } catch (_) {
      // Cache read failure falls back to the live query.
    }
    if (used === null) {
      try {
        const query = `query { viewer { accounts(filter: {accountTag: "${env.CF_ACCOUNT_ID}"}) { aiInferenceAdaptiveGroups(limit: 100, filter: {date_geq: "${today}"}) { sum { totalNeurons } } } } }`;
        const resp = await fetch("https://api.cloudflare.com/client/v4/graphql", {
          method: "POST",
          headers: {
            "content-type": "application/json",
            authorization: `Bearer ${env.CF_ANALYTICS_TOKEN}`,
          },
          body: JSON.stringify({ query }),
        });
        const data = await resp.json();
        if (resp.ok && !data.errors) {
          const groups = data?.data?.viewer?.accounts?.[0]?.aiInferenceAdaptiveGroups || [];
          let sum = 0;
          for (const g of groups) sum += Number(g?.sum?.totalNeurons) || 0;
          used = sum;
          try {
            await cache.put(
              cacheKey,
              new Response(JSON.stringify({ used }), {
                headers: {
                  "content-type": "application/json",
                  "cache-control": `public, max-age=${USAGE_CACHE_SEC}`,
                },
              })
            );
          } catch (_) {
            // Cache write failure only skips the short cache.
          }
        }
      } catch (_) {
        // Fall through to the unavailable error.
      }
    }
  }

  if (used === null) {
    return fail(503, "USAGE_UNAVAILABLE", "Usage data is not available right now.");
  }

  return json(200, {
    ok: true,
    used: Math.round(used),
    limit: NEURON_LIMIT,
    today,
    resetAt: new Date(resetAtMs).toISOString(),
    resetAtMs,
    updatedAtMs: nowMs,
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const method = request.method;

    if (method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "access-control-allow-origin": "*",
          "access-control-allow-methods": "POST, GET, OPTIONS",
          "access-control-allow-headers": `content-type, ${HEADER_NAME}`,
        },
      });
    }

    if (url.pathname === "/health" && method === "GET") {
      const provided = request.headers.get(HEADER_NAME) || "";
      if (!env.APP_HEADER || !timingSafeEqual(provided, env.APP_HEADER)) {
        return fail(401, "UNAUTHORIZED", "Not allowed.");
      }
      return json(200, { ok: true, service: "my-style-api", models: ["9b", "4b"] });
    }

    if (url.pathname === "/usage" && method === "GET") {
      return handleUsage(request, env);
    }

    if ((url.pathname === "/" || url.pathname === "/generate") && method === "POST") {
      return handleGenerate(request, env);
    }

    return fail(404, "NOT_FOUND", "Not found.");
  },
};
