package com.adedokunjudah1.mystyle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Handles the Cancel action on the ongoing painting notification. */
class CancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val jobId = intent.getStringExtra(Notifications.EXTRA_JOB_ID) ?: return
        JobStore.init(context)
        val job = JobStore.get(jobId)
        if (job != null && (job.status == JobStatus.WAITING || job.status == JobStatus.PAINTING)) {
            JobStore.setStatus(jobId, JobStatus.CANCELLED)
            JobCancellation.cancel(jobId)
        }
        Notifications.cancel(context, jobId.hashCode())
    }
}
