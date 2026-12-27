package com.adedokunjudah1.mystyle

import okhttp3.Call
import java.util.concurrent.ConcurrentHashMap

/** Tracks cancel requests for jobs, including the running network call. */
object JobCancellation {
    private val cancelled = ConcurrentHashMap.newKeySet<String>()
    private val calls = ConcurrentHashMap<String, Call>()

    fun register(jobId: String, call: Call) {
        calls[jobId] = call
        if (cancelled.contains(jobId)) call.cancel()
    }

    fun unregister(jobId: String) {
        calls.remove(jobId)
    }

    fun cancel(jobId: String) {
        cancelled.add(jobId)
        calls[jobId]?.cancel()
    }

    fun isCancelled(jobId: String): Boolean = cancelled.contains(jobId)

    fun clear(jobId: String) {
        cancelled.remove(jobId)
    }
}
