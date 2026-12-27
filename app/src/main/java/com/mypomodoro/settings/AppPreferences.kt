package com.mypomodoro.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Appearance(val label: String) {
    SYSTEM("Theo máy"), LIGHT("Sáng"), DARK("Tối");

    fun isDark(systemDark: Boolean) = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

enum class SocialApp(val label: String, vararg val packages: String) {
    FACEBOOK("Facebook", "com.facebook.katana", "com.facebook.lite"),
    TIKTOK("TikTok", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go"),
    INSTAGRAM("Instagram", "com.instagram.android", "com.instagram.lite"),
}

val reminderIntervals = listOf(15, 30, 45)

data class ReminderOptions(
    val minutes: Int = 15,
    val apps: Set<SocialApp> = SocialApp.entries.toSet(),
) {
    fun appFor(packageName: String?): SocialApp? = apps.firstOrNull { packageName in it.packages }
}

data class ReminderPermissions(
    val usage: Boolean = false,
    val overlay: Boolean = false,
    val notifications: Boolean = false,
) {
    val granted get() = usage && (overlay || notifications)
}

class AppPreferences(context: Context) {
    private val storage = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    private val _appearance = MutableStateFlow(
        Appearance.entries.firstOrNull { it.name == storage.getString("appearance", null) } ?: Appearance.SYSTEM
    )
    private val _reminder = MutableStateFlow(ReminderOptions(
        minutes = storage.getInt("reminder_minutes", 15).takeIf(reminderIntervals::contains) ?: 15,
        apps = SocialApp.entries.filter { storage.getBoolean(it.name, true) }.toSet(),
    ))

    val appearance = _appearance.asStateFlow()
    val reminder = _reminder.asStateFlow()
    var reminderEnabled: Boolean
        get() = storage.getBoolean("reminder_enabled", false)
        set(enabled) { storage.edit().putBoolean("reminder_enabled", enabled).apply() }

    fun setAppearance(value: Appearance) {
        storage.edit().putString("appearance", value.name).apply()
        _appearance.value = value
    }

    fun setReminderMinutes(minutes: Int) {
        require(minutes in reminderIntervals)
        storage.edit().putInt("reminder_minutes", minutes).apply()
        _reminder.value = _reminder.value.copy(minutes = minutes)
    }

    fun setReminderApp(app: SocialApp, enabled: Boolean) {
        storage.edit().putBoolean(app.name, enabled).apply()
        val current = _reminder.value
        _reminder.value = current.copy(apps = if (enabled) current.apps + app else current.apps - app)
    }
}
