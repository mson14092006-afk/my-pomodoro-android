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
)

data class DailyTotal(val localDate: String, val seconds: Int)

@Dao
interface FocusDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(session: FocusSession): Long

    @Query("SELECT localDate, SUM(durationSeconds) AS seconds FROM FocusSession GROUP BY localDate")
    fun totals(): Flow<List<DailyTotal>>
}

@Database(entities = [FocusSession::class], version = 1)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun focus(): FocusDao
}
