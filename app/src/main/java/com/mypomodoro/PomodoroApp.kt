package com.mypomodoro

import android.app.Application
import com.mypomodoro.settings.AppPreferences
import com.mypomodoro.data.repository.FocusRepository
import com.mypomodoro.timer.FocusTimer

class PomodoroApp : Application() {
    val settings by lazy { AppPreferences(this) }
    val repository by lazy { FocusRepository(this) }
    val sounds by lazy { com.mypomodoro.sound.SoundSettings(this) }
    val timer by lazy { FocusTimer(this, repository) }
}
