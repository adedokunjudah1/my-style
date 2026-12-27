package com.adedokunjudah1.mystyle

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

/**
 * Adds jobs to one ordered WorkManager chain. WorkManager runs the chain in order,
 * one job at a time, and keeps it alive with a foreground service while painting.
 */
object QueueManager {
    private const val QUEUE_NAME = "mystyle_queue"

    fun enqueue(context: Context, jobId: String) {
        val request = OneTimeWorkRequestBuilder<StyleWorker>()
            .setInputData(workDataOf(StyleWorker.KEY_JOB_ID to jobId))
            .addTag("mystyle")
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(QUEUE_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }
}
