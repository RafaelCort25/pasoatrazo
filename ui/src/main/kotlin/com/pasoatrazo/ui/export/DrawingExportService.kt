package com.pasoatrazo.ui.export

import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.repo.ExportResult
import com.pasoatrazo.ui.AppDependencies
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val mimeType: String, val extension: String) {
    PNG("image/png", "png"),
    JPG("image/jpeg", "jpg"),
    PROJECT("application/json", "ptrz"),
}

class PendingDocument(
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String,
)

sealed interface ExportOutcome {
    data object Saved : ExportOutcome

    /** API 24..28: the caller must open the Storage Access Framework picker. */
    data class NeedsPicker(val pending: PendingDocument) : ExportOutcome

    data class Failed(val message: String) : ExportOutcome
}

/**
 * Turns a drawing into bytes and hands them to the platform exporter.
 *
 * Shared by the editor and the gallery so both use identical naming, quality and error handling.
 */
class DrawingExportService(
    private val deps: AppDependencies,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    suspend fun export(drawing: Drawing, format: ExportFormat): ExportOutcome {
        val bytes = encode(drawing, format) ?: return ExportOutcome.Failed("No se pudo generar el archivo")
        val fileName = fileNameFor(drawing, format)
        return when (val result = deps.imageExporter.saveToGallery(bytes, fileName, format.mimeType)) {
            is ExportResult.Saved -> ExportOutcome.Saved
            is ExportResult.NeedsDocumentPicker ->
                ExportOutcome.NeedsPicker(PendingDocument(bytes, fileName, format.mimeType))
            is ExportResult.Failed -> ExportOutcome.Failed(result.message)
        }
    }

    suspend fun share(drawing: Drawing, format: ExportFormat, chooserTitle: String): ExportOutcome {
        val bytes = encode(drawing, format) ?: return ExportOutcome.Failed("No se pudo generar el archivo")
        val fileName = fileNameFor(drawing, format)
        return when (val result = deps.imageExporter.shareImage(bytes, fileName, format.mimeType, chooserTitle)) {
            is ExportResult.Failed -> ExportOutcome.Failed(result.message)
            else -> ExportOutcome.Saved
        }
    }

    suspend fun completePending(pending: PendingDocument, uri: String): ExportOutcome =
        when (val result = deps.imageExporter.saveToUri(pending.bytes, uri, pending.mimeType)) {
            is ExportResult.Saved -> ExportOutcome.Saved
            is ExportResult.Failed -> ExportOutcome.Failed(result.message)
            is ExportResult.NeedsDocumentPicker -> ExportOutcome.Failed("El destino no admite escritura")
        }

    private fun encode(drawing: Drawing, format: ExportFormat): ByteArray? = runCatching {
        when (format) {
            ExportFormat.PNG -> deps.drawingExporter.encodePng(drawing)
            ExportFormat.JPG -> deps.drawingExporter.encodeJpeg(drawing)
            ExportFormat.PROJECT -> deps.drawingExporter.encodeProject(drawing)
        }
    }.getOrNull()

    fun fileNameFor(drawing: Drawing, format: ExportFormat): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(clock()))
        val slug = slugFor(drawing.title)
        return "paso-a-trazo-$slug-$stamp.${format.extension}"
    }

    private fun slugFor(title: String): String {
        val normalized = title.lowercase(Locale.ROOT)
            .map { if (it.isLetterOrDigit()) it else '-' }
            .joinToString("")
        return normalized.split('-')
            .filter { it.isNotBlank() }
            .joinToString("-")
            .take(32)
            .ifBlank { "dibujo" }
    }
}
