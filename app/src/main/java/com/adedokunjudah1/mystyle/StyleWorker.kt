package com.adedokunjudah1.mystyle

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Paints one job. Runs inside WorkManager with a foreground service, so painting
 * continues when the user leaves the app, switches apps or closes the UI.
 */
class StyleWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_JOB_ID = "jobId"
    }

    override suspend fun doWork(): Result {
        val jobId = inputData.getString(KEY_JOB_ID) ?: return Result.success()
        val ctx = applicationContext
        JobStore.init(ctx)
        Notifications.createChannels(ctx)

        val job = JobStore.get(jobId) ?: return Result.success()
        if (job.status != JobStatus.WAITING) return Result.success()

        JobCancellation.clear(jobId)
        JobStore.setStatus(jobId, JobStatus.PAINTING, keepResult = false)

        try {
            setForeground(createForegroundInfo(job))
        } catch (_: Exception) {
            // If the foreground service cannot start we still try to paint.
        }

        var result: ApiResult? = null
        var failed: Throwable? = null
        try {
            result = withContext(Dispatchers.IO) { paint(job) }
        } catch (e: CancellationException) {
            failed = e
        } catch (e: Exception) {
            failed = e
        }

        val current = JobStore.get(jobId)
        val cancelled = JobCancellation.isCancelled(jobId) || current?.status == JobStatus.CANCELLED

        if (cancelled) {
            JobStore.setStatus(jobId, JobStatus.CANCELLED, keepResult = false)
            Notifications.cancel(ctx, jobId.hashCode())
            return Result.success()
        }

        if (failed != null) {
            val message = if (failed is CancellationException) "Cancelled." else (failed.message ?: "Painting was interrupted.")
            if (failed is CancellationException) {
                JobStore.setStatus(jobId, JobStatus.CANCELLED, keepResult = false)
            } else {
                JobStore.setStatus(jobId, JobStatus.FAILED, "MODEL_ERROR", message, keepResult = false)
                if (Prefs(ctx).notificationsEnabled()) {
                    Notifications.notifyFailure(ctx, jobId, job.displayName, message)
                }
            }
            Notifications.cancel(ctx, jobId.hashCode())
            return Result.success()
        }

        when (val r = result) {
            is ApiResult.Success -> {
                val path = ImageUtils.saveResult(ctx, jobId, r.bytes)
                if (path == null) {
                    val msg = "Could not save the result."
                    JobStore.setStatus(jobId, JobStatus.FAILED, "MODEL_ERROR", msg, keepResult = false)
                    if (Prefs(ctx).notificationsEnabled()) {
                        Notifications.notifyFailure(ctx, jobId, job.displayName, msg)
                    }
                } else {
                    val latest = JobStore.get(jobId) ?: job
                    JobStore.setStatus(jobId, JobStatus.DONE, resultPath = path)
                    // Keep the latest job fields (favorite etc.) while marking done.
                    JobStore.replace(latest.copy(status = JobStatus.DONE, resultPath = path, errorCode = "", errorMessage = ""))
                    if (Prefs(ctx).notificationsEnabled()) {
                        Notifications.notifyResult(ctx, jobId, job.displayName)
                    }
                }
            }
            is ApiResult.Failure -> {
                if (r.code == "CANCELLED") {
                    JobStore.setStatus(jobId, JobStatus.CANCELLED, keepResult = false)
                } else {
                    JobStore.setStatus(jobId, JobStatus.FAILED, r.code, r.message, keepResult = false)
                    if (Prefs(ctx).notificationsEnabled()) {
                        Notifications.notifyFailure(ctx, jobId, job.displayName, r.message)
                    }
                }
            }
            null -> {
                JobStore.setStatus(jobId, JobStatus.FAILED, "MODEL_ERROR", "No result.", keepResult = false)
            }
        }
        Notifications.cancel(ctx, jobId.hashCode())
        return Result.success()
    }

    /** Encodes the source at 1024 px and retries at 512 px when the model rejects the image. */
    private fun paint(job: StyleJob): ApiResult {
        val source = File(job.sourcePath)
        if (!source.exists()) {
            return ApiResult.Failure("INVALID_IMAGE", "The source image is missing.")
        }
        val (w, h) = ImageUtils.outputDimensions(source, job.aspect == "square")
        val large = ImageUtils.encodeForUpload(source, 1024)
            ?: return ApiResult.Failure("INVALID_IMAGE", "Could not read the source image.")
        val first = ApiClient.generate(job.id, large, job.prompt, job.modelForRequest(), w, h)
        if (first is ApiResult.Failure && first.code == "INVALID_IMAGE") {
            if (JobCancellation.isCancelled(job.id)) return ApiResult.Failure("CANCELLED", "Cancelled.")
            val small = ImageUtils.encodeForUpload(source, 512)
            if (small != null) {
                return ApiClient.generate(job.id, small, job.prompt, job.modelForRequest(), w, h)
            }
        }
        return first
    }

    private fun StyleJob.modelForRequest(): String = if (model == "4b") "4b" else "9b"

    private fun createForegroundInfo(job: StyleJob): ForegroundInfo {
        val notification = Notifications.paintingNotification(applicationContext, job.id, job.displayName)
        val id = job.id.hashCode()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }
}
