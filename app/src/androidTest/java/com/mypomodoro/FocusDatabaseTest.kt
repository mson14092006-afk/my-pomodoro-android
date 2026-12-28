package com.mypomodoro

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mypomodoro.data.local.FocusDatabase
import com.mypomodoro.data.local.FocusSession
import com.mypomodoro.data.repository.FocusRepository
import com.mypomodoro.domain.usecase.Rank
import com.mypomodoro.domain.usecase.completedStreak
import com.mypomodoro.domain.usecase.level
import com.mypomodoro.domain.usecase.rank
import com.mypomodoro.domain.usecase.totalXp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FocusDatabaseTest {
    private suspend fun withDatabase(db: FocusDatabase, test: suspend (FocusDatabase) -> Unit) {
        try {
            test(db)
        } finally {
            db.close()
        }
    }

    @Test fun sessionsAccumulateOnceAndSurviveDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "focus-test-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, FocusDatabase::class.java, name).build()
        val session = FocusSession("one", 900, 1, 2, "2026-12-04")
        try {
            withDatabase(open()) { db ->
                db.focus().insert(session)
                assertEquals(-1L, db.focus().insert(session))
                db.focus().insert(session.copy(id = "two", durationSeconds = 2700, meditation = true))
                db.focus().insert(session.copy(id = "three", localDate = "2026-12-05"))
            }
            withDatabase(open()) { db ->
                assertEquals(2700, db.focus().totals().first().single { it.localDate == "2026-12-04" }.meditationSeconds)
                val totals = db.focus().totals().first().associate { it.localDate to it.seconds }
                assertEquals(mapOf("2026-12-04" to 3600, "2026-12-05" to 900), totals)
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }

    @Test fun upgradeRetainsHistoryAndPenaltyChangesRankOnReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "focus-upgrade-${UUID.randomUUID()}.db"
        val today = LocalDate.of(2026, 12, 28)
        fun open() = Room.databaseBuilder(context, FocusDatabase::class.java, name)
            .addMigrations(FocusDatabase.addXpPenalties)
            .build()
        try {
            val file = context.getDatabasePath(name)
            file.parentFile?.mkdirs()
            SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
                old.execSQL(
                    "CREATE TABLE FocusSession (id TEXT NOT NULL PRIMARY KEY, durationSeconds INTEGER NOT NULL, " +
                        "startedAt INTEGER NOT NULL, completedAt INTEGER NOT NULL, localDate TEXT NOT NULL, " +
                        "meditation INTEGER NOT NULL DEFAULT 0)"
                )
                old.execSQL("CREATE INDEX index_FocusSession_localDate ON FocusSession(localDate)")
                repeat(8) { index ->
                    val day = today.minusDays(index.toLong()).toString()
                    old.execSQL("INSERT INTO FocusSession VALUES (?, 3600, 0, 0, ?, 0)", arrayOf("focus-$index", day))
                    old.execSQL("INSERT INTO FocusSession VALUES (?, 300, 0, 0, ?, 1)", arrayOf("meditation-$index", day))
                }
                old.version = 2
            }
            withDatabase(open()) { db ->
                val repo = FocusRepository(context, db)
                val before = repo.days.first()
                assertEquals(480, totalXp(before.values))
                assertEquals(Rank.TAP_SU, rank(totalXp(before.values)))
                assertEquals(4, level(totalXp(before.values)))
                assertEquals(8, completedStreak(before, today))
                val charges = listOf(async { repo.deductUsageXp(today, 12) }, async { repo.deductUsageXp(today, 12) })
                assertEquals(20, charges.awaitAll().sum())
                assertEquals(0, repo.deductUsageXp(today, 8))
            }
            withDatabase(open()) { db ->
                val repo = FocusRepository(context, db)
                val after = repo.days.first()
                assertEquals(460, totalXp(after.values))
                assertEquals(Rank.TAN_THU, rank(totalXp(after.values)))
                assertEquals(3, level(totalXp(after.values)))
                assertEquals(8, completedStreak(after, today))
                assertEquals(8, repo.deductUsageXp(today.plusDays(1), 8))
                repo.resetProgress()
                assertEquals(0, repo.days.first().size)
                assertEquals(0, repo.deductUsageXp(today, 8))
                db.focus().insert(FocusSession("new", 3600, 1, 2, today.toString()))
                assertEquals(20, repo.deductUsageXp(today.plusDays(1), 20))
                assertEquals(0, repo.deductUsageXp(today.plusDays(2), 2))
                db.focus().insert(FocusSession("new-meditation", 300, 1, 2, today.plusDays(2).toString(), true))
                assertEquals(40, totalXp(repo.days.first().values))
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }
}
