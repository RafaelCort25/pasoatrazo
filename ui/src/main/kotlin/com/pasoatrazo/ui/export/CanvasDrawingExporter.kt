package com.pasoatrazo.ui.export

import android.graphics.Bitmap
import android.graphics.Canvas
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.repo.DrawingExporter
import com.pasoatrazo.ui.canvas.StrokeRenderer
import java.io.ByteArrayOutputStream
import kotlinx.serialization.json.Json
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Renders a [Drawing] to bytes for export.
 *
 * Uses the same [StrokeRenderer] as the on-screen canvas, so the exported file is pixel-identical
 * to what the user drew (same curves, same eraser behaviour, same layer compositing).
 */
class CanvasDrawingExporter : DrawingExporter {

    private val json = Json { encodeDefaults = true }

    override fun encodePng(drawing: Drawing, maxDimensionPx: Int): ByteArray =
        renderToBytes(drawing, maxDimensionPx, Bitmap.CompressFormat.PNG, quality = 100, forcePaper = true)

    override fun encodeJpeg(drawing: Drawing, maxDimensionPx: Int, quality: Int): ByteArray =
        renderToBytes(drawing, maxDimensionPx, Bitmap.CompressFormat.JPEG, quality, forcePaper = true)

    override fun encodeThumbnailJpeg(drawing: Drawing, maxDimensionPx: Int, quality: Int): ByteArray =
        renderToBytes(drawing, maxDimensionPx, Bitmap.CompressFormat.JPEG, quality, forcePaper = true)

    override fun encodeProject(drawing: Drawing): ByteArray =
        json.encodeToString(Drawing.serializer(), drawing).toByteArray(Charsets.UTF_8)

    private fun renderToBytes(
        drawing: Drawing,
        maxDimensionPx: Int,
        format: Bitmap.CompressFormat,
        quality: Int,
        forcePaper: Boolean,
    ): ByteArray {
        val bitmap = renderBitmap(drawing, maxDimensionPx, forcePaper)
        return try {
            ByteArrayOutputStream().use { stream ->
                bitmap.compress(format, quality.coerceIn(1, 100), stream)
                stream.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun renderBitmap(drawing: Drawing, maxDimensionPx: Int, forcePaper: Boolean = true): Bitmap {
        val safeMax = maxDimensionPx.coerceIn(64, 4096)
        val longest = max(drawing.widthPx, drawing.heightPx).coerceAtLeast(1)
        val ratio = if (longest > safeMax) safeMax.toFloat() / longest else 1f
        val width = (drawing.widthPx * ratio).roundToInt().coerceAtLeast(1)
        val height = (drawing.heightPx * ratio).roundToInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (forcePaper) {
            canvas.drawColor(drawing.backgroundColorArgb)
        }

        val scaleX = width.toFloat() / drawing.widthPx
        val scaleY = height.toFloat() / drawing.heightPx
        val save = canvas.save()
        canvas.scale(scaleX, scaleY)
        StrokeRenderer().drawDrawing(canvas, drawing, includeBackground = false)
        canvas.restoreToCount(save)

        return bitmap
    }
}
