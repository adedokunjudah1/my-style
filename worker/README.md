# My Style API (Cloudflare Worker)

Backend for the **My Style** Android app. It uses only Cloudflare Workers AI models:

- `@cf/black-forest-labs/flux-2-klein-9b` (default, best quality)
- `@cf/black-forest-labs/flux-2-klein-4b` (fast fallback)

## Endpoints

`POST /` with `multipart/form-data`:

| Field    | Required | Notes                                        |
|----------|----------|----------------------------------------------|
| `image`  | yes      | JPG, PNG or WebP, max 6 MB                   |
| `prompt` | yes      | Final prompt text (max 4000 chars)           |
| `model`  | no       | `9b` (default) or `4b`                       |
| `width`  | no       | Output width, 256-1920                       |
| `height` | no       | Output height, 256-1920                      |
| `seed`   | no       | Integer seed                                 |

The request must also send the hidden header `x-my-style-key` with the Worker
secret `APP_HEADER`. The Android app gets this value at build time from the
GitHub Actions secret `APP_HEADER`.

Success: `200` with the generated image binary (`image/jpeg` or `image/png`).

Errors: JSON `{ "ok": false, "code": "...", "message": "..." }`

| HTTP | code             | meaning                                   |
|------|------------------|-------------------------------------------|
| 400  | BAD_REQUEST      | missing or bad form fields                |
| 401  | UNAUTHORIZED     | missing or wrong app header               |
| 413/415/422 | INVALID_IMAGE | bad, unsupported or too large image    |
| 429  | RATE_LIMITED     | over 20 generations / 10 min from one IP  |
| 429  | QUOTA_EXCEEDED   | Workers AI quota reached                  |
| 504  | TIMEOUT          | model took longer than 55 seconds         |
| 502  | MODEL_ERROR      | model failed or returned no image         |

`GET /health` (with the same hidden header) returns `{ "ok": true }`.

## Deploy

```bash
npm install
npx wrangler deploy
npx wrangler secret put APP_HEADER   # paste the hidden header value
```

The model payload follows the Cloudflare docs for FLUX.2 Klein: multipart form
data with `prompt`, `input_image_0`, `width`, `height` and `seed`, passed to
`env.AI.run()` as `{ multipart: { body, contentType } }`.
