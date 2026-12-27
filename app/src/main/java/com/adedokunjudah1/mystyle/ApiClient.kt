package com.adedokunjudah1.mystyle

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

sealed class ApiResult {
    data class Success(val bytes: ByteArray) : ApiResult()
    data class Failure(val code: String, val message: String) : ApiResult()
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
                try {
                    val json = JSONObject(text)
                    code = json.optString("code", code)
                    message = json.optString("message", message)
                } catch (_: Exception) {
                    // Keep the generic message.
                }
                if (code == "RATE_LIMITED") {
                    message = "Too many requests. Wait a few minutes and try again."
                }
                return ApiResult.Failure(code, message)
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
}
