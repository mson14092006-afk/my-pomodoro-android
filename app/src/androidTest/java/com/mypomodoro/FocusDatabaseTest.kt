package com.mypomodoro

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mypomodoro.data.local.FocusDatabase
import com.mypomodoro.data.local.FocusSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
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
}
