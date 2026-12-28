package com.mypomodoro.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class FocusSession(
    @PrimaryKey val id: String,
    val durationSeconds: Int,
    val startedAt: Long,
    val completedAt: Long,
    @ColumnInfo(index = true) val localDate: String,
    @ColumnInfo(defaultValue = "0") val meditation: Boolean = false,
)

@Entity
data class DailyXpPenalty(@PrimaryKey val localDate: String, val xp: Int)

data class DailyTotal(val localDate: String, val seconds: Int, val meditationSeconds: Int, val xpLost: Int)

private const val DAILY_TOTALS = """
    SELECT localDate, SUM(seconds) AS seconds, SUM(meditationSeconds) AS meditationSeconds,
        SUM(xpLost) AS xpLost
    FROM (
        SELECT localDate, durationSeconds AS seconds,
            CASE WHEN meditation THEN durationSeconds ELSE 0 END AS meditationSeconds, 0 AS xpLost
        FROM FocusSession
        UNION ALL
        SELECT localDate, 0 AS seconds, 0 AS meditationSeconds, xp AS xpLost
        FROM DailyXpPenalty
    )
    GROUP BY localDate
"""

@Dao
interface FocusDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(session: FocusSession): Long

    @Query(DAILY_TOTALS)
    fun totals(): Flow<List<DailyTotal>>

    @Query(DAILY_TOTALS)
    suspend fun totalsSnapshot(): List<DailyTotal>

    @Upsert
    suspend fun savePenalty(penalty: DailyXpPenalty)

    @Query("DELETE FROM DailyXpPenalty")
    suspend fun resetPenalties()

    @Query("DELETE FROM FocusSession")
    suspend fun resetProgress()
}

@Database(entities = [FocusSession::class, DailyXpPenalty::class], version = 3)
abstract class FocusDatabase : RoomDatabase() {
    companion object {
        val migration = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE FocusSession ADD COLUMN meditation INTEGER NOT NULL DEFAULT 0")
            }
        }
        val addXpPenalties = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE DailyXpPenalty (localDate TEXT NOT NULL PRIMARY KEY, xp INTEGER NOT NULL)")
            }
        }
    }
    abstract fun focus(): FocusDao
}
