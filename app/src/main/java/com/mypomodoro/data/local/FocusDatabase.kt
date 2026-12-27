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

data class DailyTotal(val localDate: String, val seconds: Int, val meditationSeconds: Int)

@Dao
interface FocusDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(session: FocusSession): Long

    @Query("SELECT localDate, SUM(durationSeconds) AS seconds, SUM(CASE WHEN meditation THEN durationSeconds ELSE 0 END) AS meditationSeconds FROM FocusSession GROUP BY localDate")
    fun totals(): Flow<List<DailyTotal>>

    @Query("DELETE FROM FocusSession")
    suspend fun resetProgress()
}

@Database(entities = [FocusSession::class], version = 2)
abstract class FocusDatabase : RoomDatabase() {
    companion object {
        val migration = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE FocusSession ADD COLUMN meditation INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
    abstract fun focus(): FocusDao
}
