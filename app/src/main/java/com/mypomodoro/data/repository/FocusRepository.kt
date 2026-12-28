package com.mypomodoro.data.repository

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.room.withTransaction
import com.mypomodoro.data.local.*
import com.mypomodoro.domain.model.Session
import com.mypomodoro.domain.usecase.selectedDuration
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import com.mypomodoro.domain.usecase.DayProgress
import com.mypomodoro.domain.usecase.totalXp
import com.mypomodoro.domain.usecase.DAILY_XP_PENALTY_LIMIT

private val Context.preferences by preferencesDataStore("focus")

class FocusRepository internal constructor(
    context: Context,
    private val database: FocusDatabase = Room.databaseBuilder(context, FocusDatabase::class.java, "focus.db")
        .addMigrations(FocusDatabase.migration, FocusDatabase.addXpPenalties)
        .build(),
) {
    private val preferences = context.preferences
    private val dao = database.focus()
    private val selected = intPreferencesKey("selected_minutes")
    private val id = stringPreferencesKey("session_id")
    private val minutes = intPreferencesKey("session_minutes")
    private val start = longPreferencesKey("started_at")
    private val deadline = longPreferencesKey("elapsed_deadline")
    private val boot = intPreferencesKey("boot_count")
    private val end = longPreferencesKey("completed_at")
    private val screenPinning = booleanPreferencesKey("screen_pinning_session")
    private val meditation = booleanPreferencesKey("meditation_session")
    private val date = stringPreferencesKey("local_date")

    val selection = preferences.data.map { selectedDuration(it[selected]) }
    val session = preferences.data.map { values ->
        values[id]?.let {
            Session(it, values[minutes] ?: return@map null, values[start] ?: return@map null,
                values[deadline] ?: return@map null, values[boot] ?: return@map null,
                values[end], values[date], values[screenPinning] ?: false, values[meditation] ?: false)
        }
    }
    val days = dao.totals().map { rows ->
        rows.associate { LocalDate.parse(it.localDate) to it.progress() }
    }

    suspend fun deductUsageXp(day: LocalDate, requested: Int): Int = database.withTransaction {
        val date = day.toString()
        val rows = dao.totalsSnapshot()
        val lostToday = rows.firstOrNull { it.localDate == date }?.xpLost ?: 0
        val deducted = minOf(requested, DAILY_XP_PENALTY_LIMIT - lostToday, totalXp(rows.map { it.progress() }))
        if (deducted <= 0) return@withTransaction 0
        dao.savePenalty(DailyXpPenalty(date, lostToday + deducted))
        deducted
    }

    suspend fun resetProgress() = database.withTransaction {
        dao.resetProgress()
        dao.resetPenalties()
    }

    private fun DailyTotal.progress() = DayProgress(
        (seconds - meditationSeconds) / 60, meditationSeconds / 60, xpLost
    )

    suspend fun choose(value: Int) { preferences.edit { it[selected] = value } }

    suspend fun save(value: Session?) {
        preferences.edit {
            if (value == null) {
                listOf(id, minutes, start, deadline, boot, end, date, screenPinning, meditation).forEach { key -> it.remove(key) }
            } else {
                it[id] = value.id
                it[minutes] = value.minutes
                it[start] = value.startedAt
                it[deadline] = value.deadline
                it[boot] = value.boot
                it[meditation] = value.meditation
                it[screenPinning] = value.usesScreenPinning
                if (value.completedAt != null && value.localDate != null) {
                    it[end] = value.completedAt
                    it[date] = value.localDate
                }
            }
        }
    }

    suspend fun credit(value: Session): Boolean =
        dao.insert(FocusSession(value.id, value.minutes * 60, value.startedAt,
            requireNotNull(value.completedAt), requireNotNull(value.localDate), value.meditation)) != -1L
}
