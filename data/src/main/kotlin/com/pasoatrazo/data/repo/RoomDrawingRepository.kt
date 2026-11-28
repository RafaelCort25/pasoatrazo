package com.pasoatrazo.data.repo

import com.pasoatrazo.data.db.DrawingDao
import com.pasoatrazo.data.db.DrawingEntity
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.repo.DrawingRepository
import com.pasoatrazo.domain.repo.DrawingSummary
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class RoomDrawingRepository(
    private val dao: DrawingDao,
    private val thumbnailDir: File,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: () -> Long = System::currentTimeMillis,
) : DrawingRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun observeDrawings(): Flow<List<DrawingSummary>> =
        dao.observeAll().map { rows -> rows.map { it.toSummary() } }

    override suspend fun load(id: Long): Drawing? = withContext(ioDispatcher) {
        val entity = dao.findById(id) ?: return@withContext null
        entity.toDrawing()
    }

    override suspend fun save(drawing: Drawing): Long = withContext(ioDispatcher) {
        val now = clock()
        val payload = json.encodeToString(Drawing.serializer(), drawing)
        if (drawing.id == 0L) {
            val entity = DrawingEntity(
                title = drawing.title,
                widthPx = drawing.widthPx,
                heightPx = drawing.heightPx,
                backgroundColorArgb = drawing.backgroundColorArgb,
                payloadJson = payload,
                strokeCount = drawing.strokeCount,
                thumbnailPath = null,
                createdAt = if (drawing.createdAt > 0) drawing.createdAt else now,
                updatedAt = now,
            )
            dao.insert(entity)
        } else {
            val existing = dao.findById(drawing.id)
            val entity = DrawingEntity(
                id = drawing.id,
                title = drawing.title.ifBlank { existing?.title.orEmpty() },
                widthPx = drawing.widthPx,
                heightPx = drawing.heightPx,
                backgroundColorArgb = drawing.backgroundColorArgb,
                payloadJson = payload,
                strokeCount = drawing.strokeCount,
                thumbnailPath = existing?.thumbnailPath,
                createdAt = existing?.createdAt ?: drawing.createdAt,
                updatedAt = now,
            )
            dao.update(entity)
            drawing.id
        }
    }

    override suspend fun delete(id: Long): Unit = withContext(ioDispatcher) {
        dao.deleteById(id)
        thumbnailFile(id).delete()
        Unit
    }

    override suspend fun duplicate(id: Long, newTitle: String): Long? = withContext(ioDispatcher) {
        val original = dao.findById(id)?.toDrawing() ?: return@withContext null
        val copy = original.copy(
            id = 0L,
            title = newTitle,
            createdAt = 0L,
            updatedAt = 0L,
        )
        save(copy)
    }

    override suspend fun saveThumbnail(drawingId: Long, jpegBytes: ByteArray): String? =
        withContext(ioDispatcher) {
            if (jpegBytes.isEmpty()) return@withContext null
            thumbnailDir.mkdirs()
            val file = thumbnailFile(drawingId)
            file.writeBytes(jpegBytes)
            dao.updateThumbnail(drawingId, file.absolutePath)
            file.absolutePath
        }

    override suspend fun findLatestDraft(): Drawing? = withContext(ioDispatcher) {
        dao.findLatest()?.toDrawing()
    }

    private fun thumbnailFile(drawingId: Long): File = File(thumbnailDir, "thumb_$drawingId.jpg")

    private fun DrawingEntity.toDrawing(): Drawing? = runCatching {
        json.decodeFromString(Drawing.serializer(), payloadJson).copy(
            id = id,
            title = title,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }.getOrNull()

    private fun DrawingEntity.toSummary() = DrawingSummary(
        id = id,
        title = title,
        updatedAt = updatedAt,
        thumbnailPath = thumbnailPath?.takeIf { File(it).exists() },
        strokeCount = strokeCount,
    )
}
