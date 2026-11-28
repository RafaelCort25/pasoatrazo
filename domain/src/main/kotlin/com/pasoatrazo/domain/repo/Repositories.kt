package com.pasoatrazo.domain.repo

import com.pasoatrazo.domain.model.AppSettings
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Lesson
import com.pasoatrazo.domain.model.LessonProgress
import com.pasoatrazo.domain.model.StreakState
import kotlinx.coroutines.flow.Flow

/** Lightweight row for the gallery grid; the full drawing is loaded on demand. */
data class DrawingSummary(
    val id: Long,
    val title: String,
    val updatedAt: Long,
    val thumbnailPath: String?,
    val strokeCount: Int,
)

interface DrawingRepository {
    fun observeDrawings(): Flow<List<DrawingSummary>>

    suspend fun load(id: Long): Drawing?

    /** Inserts when [Drawing.id] is 0, updates otherwise. Returns the stored id. */
    suspend fun save(drawing: Drawing): Long

    suspend fun delete(id: Long)

    /** [newTitle] is supplied by the UI so the copy is named in the user's language. */
    suspend fun duplicate(id: Long, newTitle: String): Long?

    suspend fun saveThumbnail(drawingId: Long, jpegBytes: ByteArray): String?

    suspend fun findLatestDraft(): Drawing?
}

interface LessonRepository {
    suspend fun lessons(): List<Lesson>

    suspend fun lesson(id: String): Lesson?

    /** Parsing problems are returned instead of thrown so one broken file cannot break the list. */
    suspend fun loadIssues(): List<String>
}

interface ProgressRepository {
    fun observeProgress(): Flow<Map<String, LessonProgress>>

    fun observeStreak(): Flow<StreakState>

    suspend fun markStepCompleted(lessonId: String, stepIndex: Int, totalSteps: Int, todayEpochDay: Long)

    suspend fun markLessonCompleted(lessonId: String, totalSteps: Int, todayEpochDay: Long)

    suspend fun resetProgress()
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>

    suspend fun update(transform: (AppSettings) -> AppSettings)
}

/** Byte-level export so the UI never touches MediaStore or SAF details. */
interface ImageExporter {
    suspend fun saveToGallery(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): ExportResult

    /** Writes to a user-picked document uri (the SAF path used on API 24..28). */
    suspend fun saveToUri(
        bytes: ByteArray,
        uri: String,
        mimeType: String,
    ): ExportResult

    /** Hands the bytes to the system share sheet through a content:// uri. */
    suspend fun shareImage(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        chooserTitle: String,
    ): ExportResult
}

sealed interface ExportResult {
    data class Saved(val location: String) : ExportResult

    /** Android 24..28 have no permission-free MediaStore insert, so the UI must open SAF. */
    data object NeedsDocumentPicker : ExportResult

    data class Failed(val message: String) : ExportResult
}

/** Renders a [Drawing] to encoded bytes. Implemented with android.graphics in :ui. */
interface DrawingExporter {
    fun encodePng(drawing: Drawing, maxDimensionPx: Int = 2048): ByteArray

    fun encodeJpeg(drawing: Drawing, maxDimensionPx: Int = 2048, quality: Int = 92): ByteArray

    fun encodeThumbnailJpeg(drawing: Drawing, maxDimensionPx: Int = 480, quality: Int = 80): ByteArray

    /** Project file: the drawing model as JSON, re-openable in the app. */
    fun encodeProject(drawing: Drawing): ByteArray
}
