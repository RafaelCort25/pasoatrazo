package com.pasoatrazo.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * A drawing is stored as one row: identity and timestamps for cheap gallery queries, plus the
 * stroke model serialised as JSON. Normalising strokes into their own table would multiply write
 * cost on every stroke for no query benefit — the app never filters by stroke.
 */
@Entity(tableName = "drawings")
data class DrawingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    @ColumnInfo(name = "width_px") val widthPx: Int,
    @ColumnInfo(name = "height_px") val heightPx: Int,
    @ColumnInfo(name = "background_argb") val backgroundColorArgb: Int,
    @ColumnInfo(name = "payload_json") val payloadJson: String,
    @ColumnInfo(name = "stroke_count") val strokeCount: Int,
    @ColumnInfo(name = "thumbnail_path") val thumbnailPath: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "lesson_progress", primaryKeys = ["lesson_id"])
data class LessonProgressEntity(
    @ColumnInfo(name = "lesson_id") val lessonId: String,
    @ColumnInfo(name = "completed_steps") val completedSteps: Int,
    val completed: Boolean,
    @ColumnInfo(name = "last_practiced_at") val lastPracticedAt: Long,
)

@Entity(tableName = "streak")
data class StreakEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    @ColumnInfo(name = "current_streak") val currentStreak: Int,
    @ColumnInfo(name = "longest_streak") val longestStreak: Int,
    @ColumnInfo(name = "last_practice_epoch_day") val lastPracticeEpochDay: Long?,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Dao
interface DrawingDao {
    @Query("SELECT * FROM drawings ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<DrawingEntity>>

    @Query("SELECT * FROM drawings WHERE id = :id")
    suspend fun findById(id: Long): DrawingEntity?

    @Query("SELECT * FROM drawings ORDER BY updated_at DESC LIMIT 1")
    suspend fun findLatest(): DrawingEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: DrawingEntity): Long

    @Update
    suspend fun update(entity: DrawingEntity)

    @Query("DELETE FROM drawings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE drawings SET thumbnail_path = :path WHERE id = :id")
    suspend fun updateThumbnail(id: Long, path: String?)

    @Query("SELECT COUNT(*) FROM drawings")
    suspend fun count(): Int
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM lesson_progress")
    fun observeAll(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress")
    suspend fun all(): List<LessonProgressEntity>

    @Query("SELECT * FROM lesson_progress WHERE lesson_id = :lessonId")
    suspend fun find(lessonId: String): LessonProgressEntity?

    @Upsert
    suspend fun upsert(entity: LessonProgressEntity)

    @Query("DELETE FROM lesson_progress")
    suspend fun clearProgress()

    @Query("SELECT * FROM streak WHERE id = 1")
    fun observeStreak(): Flow<StreakEntity?>

    @Query("SELECT * FROM streak WHERE id = 1")
    suspend fun streak(): StreakEntity?

    @Upsert
    suspend fun upsertStreak(entity: StreakEntity)
}

@Database(
    entities = [DrawingEntity::class, LessonProgressEntity::class, StreakEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PasoATrazoDatabase : RoomDatabase() {
    abstract fun drawings(): DrawingDao

    abstract fun progress(): ProgressDao

    companion object {
        const val NAME = "paso_a_trazo.db"
    }
}
