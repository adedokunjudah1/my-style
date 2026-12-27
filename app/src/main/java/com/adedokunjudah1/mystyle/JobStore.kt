package com.adedokunjudah1.mystyle

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.io.File

/**
 * Process-wide store for queue jobs and history.
 * Backed by a JSON file so results are kept even if the app UI was closed.
 */
object JobStore {
    private const val FILE_NAME = "jobs.json"

    private val lock = Any()
    private val _jobs = MutableStateFlow<List<StyleJob>>(emptyList())
    val jobs: StateFlow<List<StyleJob>> = _jobs.asStateFlow()

    private var file: File? = null

    fun init(context: Context) {
        synchronized(lock) {
            if (file != null) return
            val f = File(context.applicationContext.filesDir, FILE_NAME)
            file = f
            _jobs.value = read(f)
        }
    }

    private fun read(f: File): List<StyleJob> {
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            val list = ArrayList<StyleJob>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(StyleJob.fromJson(o))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persist(list: List<StyleJob>) {
        val f = file ?: return
        try {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            f.writeText(arr.toString())
        } catch (_: Exception) {
            // Disk write failure is not fatal for the running session.
        }
    }

    private fun update(transform: (List<StyleJob>) -> List<StyleJob>) {
        synchronized(lock) {
            val next = transform(_jobs.value)
            _jobs.value = next
            persist(next)
        }
    }

    fun get(id: String): StyleJob? = _jobs.value.firstOrNull { it.id == id }

    fun add(job: StyleJob) {
        update { list -> list + job }
    }

    fun replace(job: StyleJob) {
        update { list -> list.map { if (it.id == job.id) job else it } }
    }

    fun setStatus(
        id: String,
        status: JobStatus,
        errorCode: String = "",
        errorMessage: String = "",
        resultPath: String? = null,
        keepResult: Boolean = true
    ) {
        update { list ->
            list.map { j ->
                if (j.id != id) j
                else j.copy(
                    status = status,
                    errorCode = errorCode,
                    errorMessage = errorMessage,
                    resultPath = when {
                        resultPath != null -> resultPath
                        keepResult -> j.resultPath
                        else -> null
                    }
                )
            }
        }
    }

    fun remove(id: String) {
        update { list -> list.filterNot { it.id == id } }
    }
}
