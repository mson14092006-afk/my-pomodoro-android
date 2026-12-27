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

val reminderIntervals = listOf(15, 30, 45)

data class ReminderOptions(
    val minutes: Int = 15,
    val apps: Set<String> = emptySet(),
) {
    fun tracks(packageName: String?) = packageName != null && packageName in apps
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
    init {
        if (!storage.contains("reminder_packages")) {
            // The old switches defaulted to on, so they were not a saved app selection.
            storage.edit().putStringSet("reminder_packages", emptySet())
                .putBoolean("reminder_enabled", false).apply()
        }
    }

    private val _appearance = MutableStateFlow(
        Appearance.entries.firstOrNull { it.name == storage.getString("appearance", null) } ?: Appearance.SYSTEM
    )
    private val _reminder = MutableStateFlow(ReminderOptions(
        minutes = storage.getInt("reminder_minutes", 15).takeIf(reminderIntervals::contains) ?: 15,
        apps = storage.getStringSet("reminder_packages", emptySet()).orEmpty().toSet(),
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

    fun setReminderApps(packages: Set<String>) {
        val selected = packages.toSet()
        storage.edit().putStringSet("reminder_packages", selected).also {
            if (selected.isEmpty()) it.putBoolean("reminder_enabled", false)
        }.apply()
        _reminder.value = _reminder.value.copy(apps = selected)
    }
}
