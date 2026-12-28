package com.adedokunjudah1.mystyle

import android.content.Context

data class AppSettings(
    val model: String = "4b",          // "4b" = Klein 4B Fast (default), "9b" = Klein 9B Best
    val outputMode: String = "keep",   // "keep" = Keep Aspect Ratio, "square" = Square
    val notifications: Boolean = true,
    val notificationsAsked: Boolean = false
)

class Prefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("mystyle_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings = AppSettings(
        model = sp.getString("model", "4b") ?: "4b",
        outputMode = sp.getString("output_mode", "keep") ?: "keep",
        notifications = sp.getBoolean("notifications", true),
        notificationsAsked = sp.getBoolean("notifications_asked", false)
    )

    fun saveSettings(s: AppSettings) {
        sp.edit()
            .putString("model", s.model)
            .putString("output_mode", s.outputMode)
            .putBoolean("notifications", s.notifications)
            .putBoolean("notifications_asked", s.notificationsAsked)
            .apply()
    }

    fun notificationsEnabled(): Boolean = sp.getBoolean("notifications", true)

    fun favoriteStyles(): Set<String> = sp.getStringSet("favorite_styles", emptySet())?.toSet() ?: emptySet()

    fun saveFavoriteStyles(ids: Set<String>) {
        sp.edit().putStringSet("favorite_styles", ids).apply()
    }

    fun recentStyles(): List<String> =
        (sp.getString("recent_styles", "") ?: "").split(",").map { it.trim() }.filter { it.isNotEmpty() }

    fun saveRecentStyles(ids: List<String>) {
        sp.edit().putString("recent_styles", ids.joinToString(",")).apply()
    }
}
