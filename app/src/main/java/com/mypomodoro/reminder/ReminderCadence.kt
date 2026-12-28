package com.mypomodoro.reminder

internal class ReminderCadence(private val intervalMillis: Long) {
    private var next: Long? = null

    fun tick(now: Long): Boolean {
        val due = next
        if (due != null && now < due) return false
        restart(now)
        return due != null
    }

    fun restart(now: Long) { next = now + intervalMillis }

    fun reset() { next = null }
}
