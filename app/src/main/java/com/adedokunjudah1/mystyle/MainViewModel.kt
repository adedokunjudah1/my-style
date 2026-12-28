package com.adedokunjudah1.mystyle

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class Screen { HOME, QUEUE, HISTORY, SETTINGS }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)

    var settings by mutableStateOf(prefs.loadSettings())
        private set

    var currentImagePath by mutableStateOf<String?>(null)
    var selectedStyleId by mutableStateOf<String?>(null)
    var strength by mutableStateOf(Strength.NORMAL)
    var subjectType by mutableStateOf(SubjectType.AUTO)
    var customPrompt by mutableStateOf("")

    var screen by mutableStateOf(Screen.HOME)
    var resultJobId by mutableStateOf<String?>(null)

    var recentStyleIds by mutableStateOf(prefs.recentStyles())
        private set
    var favoriteStyleIds by mutableStateOf(prefs.favoriteStyles())
        private set

    /** One-shot snackbar message. */
    var message by mutableStateOf<String?>(null)

    /** Today's Workers AI usage, shown in Settings. */
    var usage by mutableStateOf<UsageResult.Success?>(null)
        private set
    var usageError by mutableStateOf<String?>(null)
        private set
    var usageLoading by mutableStateOf(false)
        private set

    val jobs: StateFlow<List<StyleJob>> = JobStore.jobs

    // ---------------- image input ----------------

    fun setImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                ImageUtils.saveSourceFromUri(getApplication(), uri)
            }
            if (path != null) {
                currentImagePath = path
                screen = Screen.HOME
                message = "Image ready. Pick a style."
            } else {
                message = "Could not load that image."
            }
        }
    }

    fun setImageFromFile(path: String) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                ImageUtils.saveSourceFromFile(getApplication(), path)
            }
            if (saved != null) {
                currentImagePath = saved
                screen = Screen.HOME
            } else {
                message = "Could not use that photo."
            }
        }
    }

    /** Handles an image shared from another app (Gallery, WhatsApp, Files, browser). */
    fun handleShareIntent(intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_SEND) return
        val type = intent.type.orEmpty()
        if (type.isNotEmpty() && !type.startsWith("image/")) return
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (uri != null) {
            resultJobId = null
            screen = Screen.HOME
            setImageFromUri(uri)
        }
    }

    // ---------------- selection ----------------

    fun selectStyle(id: String) {
        selectedStyleId = id
    }

    fun toggleFavoriteStyle(id: String) {
        val next = if (favoriteStyleIds.contains(id)) favoriteStyleIds - id else favoriteStyleIds + id
        favoriteStyleIds = next
        prefs.saveFavoriteStyles(next)
    }

    private fun addRecent(id: String) {
        val next = (listOf(id) + recentStyleIds.filter { it != id }).take(5)
        recentStyleIds = next
        prefs.saveRecentStyles(next)
    }

    // ---------------- settings ----------------

    fun updateSettings(newSettings: AppSettings) {
        settings = newSettings
        prefs.saveSettings(newSettings)
    }

    fun markNotificationsAsked() {
        if (!settings.notificationsAsked) updateSettings(settings.copy(notificationsAsked = true))
    }

    /** Loads today's Workers AI neuron usage from the Worker. */
    fun refreshUsage() {
        if (usageLoading) return
        usageLoading = true
        viewModelScope.launch {
            when (val r = withContext(Dispatchers.IO) { ApiClient.fetchUsage() }) {
                is UsageResult.Success -> {
                    usage = r
                    usageError = null
                }
                is UsageResult.Failure -> usageError = r.message
            }
            usageLoading = false
        }
    }

    // ---------------- queue actions ----------------

    fun generate(): Boolean {
        val image = currentImagePath
        if (image == null || !File(image).exists()) {
            message = "Add an image first."
            return false
        }
        val custom = customPrompt.trim()
        val style = StyleCatalog.find(selectedStyleId)
        if (style == null && custom.isEmpty()) {
            message = "Pick a style first."
            return false
        }
        val finalPrompt = PromptBuilder.build(style?.prompt, custom, subjectType, strength)
        val job = StyleJob(
            styleId = style?.id ?: "custom",
            styleName = style?.name ?: "Custom Prompt",
            emoji = style?.emoji ?: "\u270D\uFE0F",
            colors = style?.colors ?: listOf(0xFF5A4318, 0xFF1C1408),
            prompt = finalPrompt,
            isCustom = custom.isNotEmpty(),
            sourcePath = image,
            model = settings.model,
            aspect = settings.outputMode,
            strength = strength
        )
        JobStore.add(job)
        QueueManager.enqueue(getApplication(), job.id)
        if (style != null) {
            addRecent(style.id)
            if (custom.isNotEmpty()) {
                message = "Added to queue: ${style.name} (custom prompt)"
            } else {
                message = "Added to queue: ${style.name}"
            }
        } else {
            message = "Added to queue: Custom Prompt"
        }
        return true
    }

    fun cancelJob(id: String) {
        val job = JobStore.get(id) ?: return
        if (job.status == JobStatus.WAITING || job.status == JobStatus.PAINTING) {
            JobStore.setStatus(id, JobStatus.CANCELLED, keepResult = false)
            JobCancellation.cancel(id)
            Notifications.cancel(getApplication(), id.hashCode())
            message = "Cancelled: ${job.displayName}"
        }
    }

    fun retryJob(id: String, useFastModel: Boolean) {
        val job = JobStore.get(id) ?: return
        JobCancellation.clear(id)
        JobStore.replace(
            job.copy(
                status = JobStatus.WAITING,
                errorCode = "",
                errorMessage = "",
                resultPath = null,
                model = if (useFastModel) "4b" else job.model
            )
        )
        QueueManager.enqueue(getApplication(), id)
        message = if (useFastModel) "Retrying with Klein 4B Fast" else "Retrying ${job.displayName}"
    }

    fun regenerate(jobId: String) {
        val job = JobStore.get(jobId) ?: return
        val newJob = job.copy(
            id = UUID.randomUUID().toString(),
            status = JobStatus.WAITING,
            errorCode = "",
            errorMessage = "",
            resultPath = null,
            createdAt = System.currentTimeMillis(),
            favorite = false,
            model = settings.model,
            aspect = settings.outputMode
        )
        JobStore.add(newJob)
        QueueManager.enqueue(getApplication(), newJob.id)
        resultJobId = null
        screen = Screen.QUEUE
        message = "Added to queue: ${newJob.displayName}"
    }

    fun tryAnotherStyle(jobId: String) {
        val job = JobStore.get(jobId) ?: return
        resultJobId = null
        if (File(job.sourcePath).exists()) currentImagePath = job.sourcePath
        if (StyleCatalog.find(job.styleId) != null) selectedStyleId = job.styleId
        screen = Screen.HOME
        message = "Pick another style for this image."
    }

    fun toggleFavoriteJob(id: String) {
        val job = JobStore.get(id) ?: return
        JobStore.replace(job.copy(favorite = !job.favorite))
    }

    fun deleteJob(id: String) {
        val job = JobStore.get(id) ?: return
        if (job.status == JobStatus.WAITING || job.status == JobStatus.PAINTING) {
            JobCancellation.cancel(id)
        }
        ImageUtils.deleteFile(job.resultPath)
        val source = job.sourcePath
        val inUse = JobStore.jobs.value.any { it.id != id && it.sourcePath == source }
        if (!inUse && source.isNotBlank() && source.contains("/sources/")) {
            ImageUtils.deleteFile(source)
            if (currentImagePath == source) currentImagePath = null
        }
        JobStore.remove(id)
        if (resultJobId == id) resultJobId = null
        message = "Deleted ${job.displayName}"
    }

    fun saveResultToGallery(jobId: String) {
        val job = JobStore.get(jobId) ?: return
        val path = job.resultPath ?: return
        val ok = ImageUtils.saveToGallery(getApplication(), File(path))
        message = if (ok) "Saved to Gallery" else "Could not save to Gallery"
    }

    fun shareResult(jobId: String) {
        val job = JobStore.get(jobId) ?: return
        val path = job.resultPath ?: return
        ImageUtils.shareImage(getApplication(), File(path))
    }

    // ---------------- navigation ----------------

    fun openResult(jobId: String) {
        resultJobId = jobId
    }

    fun closeResult() {
        resultJobId = null
    }

    fun openQueueFromNotification() {
        resultJobId = null
        screen = Screen.QUEUE
    }

    fun openResultFromNotification(jobId: String?) {
        val job = if (jobId == null) null else JobStore.get(jobId)
        if (job != null) {
            screen = Screen.QUEUE
            resultJobId = job.id
        } else {
            resultJobId = null
            screen = Screen.QUEUE
        }
    }
}
