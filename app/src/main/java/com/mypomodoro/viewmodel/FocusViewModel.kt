package com.mypomodoro.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mypomodoro.PomodoroApp
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PomodoroApp
    val settings = app.settings
    val sounds = app.sounds
    val timer = app.timer
    val session = timer.session.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val selection = app.repository.selection.stateIn(viewModelScope, SharingStarted.Eagerly, 30)
    val days = app.repository.days.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun resetProgress() { viewModelScope.launch { timer.resetProgress() } }

    fun choose(minutes: Int) { viewModelScope.launch { app.repository.choose(minutes) } }
    fun cancelMeditation() { viewModelScope.launch { timer.cancelMeditation() } }
    fun finish(credit: Boolean) { viewModelScope.launch { timer.dismiss(credit) } }
}
