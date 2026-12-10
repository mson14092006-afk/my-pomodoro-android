package com.mypomodoro.screenpinning

import android.app.ActivityManager
import android.content.Context

class ScreenPinning(context: Context) {
    private val manager = context.getSystemService(ActivityManager::class.java)

    val active: Boolean
        get() = manager.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_PINNED
}
