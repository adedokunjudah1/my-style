package com.adedokunjudah1.mystyle

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

sealed class ApiResult {
    data class Success(val bytes: ByteArray) : ApiResult()
    data class Failure(val code: String, val message: String, val resetAtMs: Long? = null) : ApiResult()
}

sealed class UsageResult {
    data class Success(val used: Int, val limit: Int, val resetAtMs: Long, val updatedAtMs: Long) : UsageResult()
    data class Failure(val message: String) : UsageResult()
}

/** Talks to the My Style Cloudflare Worker. The URL and hidden header come from BuildConfig. */
object ApiClient {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(100, TimeUnit.SECONDS)
        .callTimeout(110, TimeUnit.SECONDS)
        .build()

    fun generate(
        jobId: String,
        imageBytes: ByteArray,
        prompt: String,
        model: String,
        width: Int,
        height: Int
    ): ApiResult {
        val base = BuildConfig.WORKER_URL.trim().trimEnd('/')
        val header = BuildConfig.APP_HEADER
        if (base.isBlank() || header.isBlank()) {
            return ApiResult.Failure("CONFIG", "This build is missing its service settings.")
        }

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("prompt", prompt)
            .addFormDataPart("model", model)
            .addFormDataPart("width", width.toString())
            .addFormDataPart("height", height.toString())
            .addFormDataPart("image", "input.jpg", imageBytes.toRequestBody("image/jpeg".toMediaType()))
            .build()

        val request = Request.Builder()
            .url("$base/")
            .header("x-my-style-key", header)
            .post(body)
            .build()

        val call = client.newCall(request)
        JobCancellation.register(jobId, call)
        try {
            call.execute().use { resp ->
                val contentType = resp.header("Content-Type").orEmpty()
                if (resp.isSuccessful && contentType.startsWith("image/")) {
                    val bytes = resp.body?.bytes()
                    if (bytes == null || bytes.isEmpty()) {
                        return ApiResult.Failure("MODEL_ERROR", "The server sent an empty image.")
                    }
                    return ApiResult.Success(bytes)
                }
                val text = resp.body?.string().orEmpty()
                var code = "MODEL_ERROR"
                var message = "Server error (${resp.code})."
                var resetAtMs: Long? = null
                try {
                    val json = JSONObject(text)
                    code = json.optString("code", code)
                    message = json.optString("message", message)
                    resetAtMs = json.optLong("resetAtMs", 0L).takeIf { it > 0L }
                        ?: json.optString("resetAt", "").takeIf { it.isNotBlank() }?.let {
                            runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
                        }
                } catch (_: Exception) {
                    // Keep the generic message.
                }
                if (code == "RATE_LIMITED") {
                    message = "Too many requests. Wait a few minutes and try again."
                }
                if (code == "QUOTA_EXCEEDED") {
                    val reset = resetAtMs
                    if (reset != null) {
                        val base = "Daily AI limit reached. Retry after ${formatTime(reset)}."
                        message = if (model == "9b") "$base Or switch to Klein 4B Fast." else base
                    } else {
                        message = if (model == "9b") {
                            "Daily AI limit reached. Retry later or switch to Klein 4B Fast."
                        } else {
                            "Daily AI limit reached. Retry later."
                        }
                    }
                }
                return ApiResult.Failure(code, message, resetAtMs)
            }
        } catch (e: IOException) {
            if (JobCancellation.isCancelled(jobId)) {
                return ApiResult.Failure("CANCELLED", "Cancelled.")
            }
            val m = e.message.orEmpty()
            return if (e is SocketTimeoutException || m.contains("timeout", true) || m.contains("timed out", true)) {
                ApiResult.Failure("TIMEOUT", "The server took too long. Try again.")
            } else {
                ApiResult.Failure("NETWORK", "No connection to the painting service. Check your internet and try again.")
            }
        } catch (e: Exception) {
            return ApiResult.Failure("MODEL_ERROR", e.message ?: "Unknown error.")
        } finally {
            JobCancellation.unregister(jobId)
        }
    }

    /** Reads today's Workers AI neuron usage from the Worker (/usage). */
    fun fetchUsage(): UsageResult {
        val base = BuildConfig.WORKER_URL.trim().trimEnd('/')
        val header = BuildConfig.APP_HEADER
        if (base.isBlank() || header.isBlank()) {
            return UsageResult.Failure("This build is missing its service settings.")
        }
        val request = Request.Builder()
            .url("$base/usage")
            .header("x-my-style-key", header)
            .get()
            .build()
        val shortClient = client.newBuilder().callTimeout(15, TimeUnit.SECONDS).build()
        return try {
            shortClient.newCall(request).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(text) }.getOrNull()
                if (resp.isSuccessful && json != null && json.optBoolean("ok", false)) {
                    val now = System.currentTimeMillis()
                    val resetAt = json.optLong("resetAtMs", 0L).takeIf { it > 0L } ?: nextUtcMidnight(now)
                    return UsageResult.Success(
                        used = json.optDouble("used", 0.0).toInt().coerceAtLeast(0),
                        limit = json.optInt("limit", 10000),
                        resetAtMs = resetAt,
                        updatedAtMs = json.optLong("updatedAtMs", now)
                    )
                }
                val msg = json?.optString("message", "").orEmpty().ifBlank { "Could not load usage right now." }
                UsageResult.Failure(msg)
            }
        } catch (_: IOException) {
            UsageResult.Failure("No connection to the usage service. Check your internet and try again.")
        } catch (e: Exception) {
            UsageResult.Failure(e.message ?: "Could not load usage right now.")
        }
    }

    private fun nextUtcMidnight(nowMs: Long): Long {
        val day = Instant.ofEpochMilli(nowMs).atZone(ZoneOffset.UTC).toLocalDate().plusDays(1)
        return day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    private fun formatTime(ms: Long): String =
        DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(ms))
}
