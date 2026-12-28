package com.mypomodoro.reminder

internal class ReminderForeground {
    private var latestResumeAt = Long.MIN_VALUE
    private var latestOutsideAt = Long.MIN_VALUE
    var packageName: String? = null
        private set

    // Return true when a previously unseen event interrupted tracked usage.
    fun resume(time: Long, packageName: String, tracked: Boolean): Boolean {
        if (time >= latestResumeAt) {
            latestResumeAt = time
            this.packageName = packageName
        }
        if (tracked || time <= latestOutsideAt) return false

        latestOutsideAt = time
        return true
    }

    fun clear() {
        latestResumeAt = Long.MIN_VALUE
        latestOutsideAt = Long.MIN_VALUE
        packageName = null
    }
}
