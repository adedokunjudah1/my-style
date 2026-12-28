package com.adedokunjudah1.mystyle

import org.json.JSONObject
import java.util.UUID

enum class JobStatus(val label: String) {
    WAITING("Waiting"),
    PAINTING("Painting"),
    DONE("Done"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

data class StyleJob(
    val id: String = UUID.randomUUID().toString(),
    val styleId: String,
    val styleName: String,
    val emoji: String,
    val colors: List<Long>,
    val prompt: String,
    val isCustom: Boolean = false,
    val sourcePath: String,
    val resultPath: String? = null,
    val status: JobStatus = JobStatus.WAITING,
    val errorCode: String = "",
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val favorite: Boolean = false,
    val model: String = "4b",
    val aspect: String = "keep",
    val strength: Strength = Strength.NORMAL
) {
    val displayName: String get() = if (isCustom) "Custom Prompt" else styleName

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("styleId", styleId)
        put("styleName", styleName)
        put("emoji", emoji)
        put("colors", org.json.JSONArray().apply { colors.forEach { put(it) } })
        put("prompt", prompt)
        put("isCustom", isCustom)
        put("sourcePath", sourcePath)
        put("resultPath", resultPath ?: "")
        put("status", status.name)
        put("errorCode", errorCode)
        put("errorMessage", errorMessage)
        put("createdAt", createdAt)
        put("favorite", favorite)
        put("model", model)
        put("aspect", aspect)
        put("strength", strength.name)
    }

    companion object {
        fun fromJson(o: JSONObject): StyleJob {
            val colorsArr = o.optJSONArray("colors")
            val colors = ArrayList<Long>()
            if (colorsArr != null) {
                for (i in 0 until colorsArr.length()) colors.add(colorsArr.optLong(i))
            }
            val status = runCatching { JobStatus.valueOf(o.optString("status", "WAITING")) }
                .getOrDefault(JobStatus.WAITING)
            val strength = runCatching { Strength.valueOf(o.optString("strength", "NORMAL")) }
                .getOrDefault(Strength.NORMAL)
            return StyleJob(
                id = o.optString("id", UUID.randomUUID().toString()),
                styleId = o.optString("styleId", ""),
                styleName = o.optString("styleName", "Style"),
                emoji = o.optString("emoji", "\uD83C\uDFA8"),
                colors = colors,
                prompt = o.optString("prompt", ""),
                isCustom = o.optBoolean("isCustom", false),
                sourcePath = o.optString("sourcePath", ""),
                resultPath = o.optString("resultPath", "").ifBlank { null },
                status = status,
                errorCode = o.optString("errorCode", ""),
                errorMessage = o.optString("errorMessage", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                favorite = o.optBoolean("favorite", false),
                model = o.optString("model", "4b"),
                aspect = o.optString("aspect", "keep"),
                strength = strength
            )
        }
    }
}
