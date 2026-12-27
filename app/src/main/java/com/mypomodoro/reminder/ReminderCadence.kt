package com.mypomodoro.reminder

internal class ReminderCadence(private val intervalMillis: Long = 15 * 60_000L) {
    private var next: Long? = null

    fun tick(now: Long): Boolean {
        val due = next
        if (due != null && now < due) return false
        next = now + intervalMillis
        return due != null
    }

    fun reset() { next = null }
}
