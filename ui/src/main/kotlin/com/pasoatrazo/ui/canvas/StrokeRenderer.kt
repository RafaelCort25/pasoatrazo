package com.pasoatrazo.ui.canvas

import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import com.pasoatrazo.domain.canvas.Smoothing
import com.pasoatrazo.domain.model.BrushSpec
import com.pasoatrazo.domain.model.BrushType
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Stroke
import com.pasoatrazo.domain.model.StrokePoint

/**
 * Rasterises strokes with the platform canvas.
 *
 * The same renderer paints the on-screen canvas and the exported PNG, so what the user sees is
 * exactly what gets exported. Paths are cached per stroke id: redrawing a 500-stroke document
 * reuses geometry instead of rebuilding curves on every frame.
 */
class StrokeRenderer {

    private val pathCache = HashMap<Long, Path>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun invalidate(strokeId: Long) {
        pathCache.remove(strokeId)
    }

    fun clearCache() = pathCache.clear()

    fun drawDrawing(canvas: Canvas, drawing: Drawing, includeBackground: Boolean = false) {
        if (includeBackground) {
            canvas.drawColor(drawing.backgroundColorArgb)
        }
        drawLayers(canvas, drawing, liveStroke = null)
    }

    /**
     * Draws the drawing plus the stroke currently under the finger.
     *
     * Layers that contain an eraser stroke are composited in an isolated layer so a Clear blend
     * only removes pixels from *that* layer instead of punching a hole through the drawing.
     */
    fun drawLayers(canvas: Canvas, drawing: Drawing, liveStroke: LiveStroke?) {
        for (layer in drawing.layers) {
            if (!layer.visible || layer.opacity <= 0.001f) continue
            val hasEraser = layer.strokes.any { it.isEraser }
            val needsLayer = hasEraser || layer.opacity < 0.999f

            val saveCount = if (needsLayer) {
                canvas.saveLayerAlpha(null, (layer.opacity.coerceIn(0f, 1f) * 255).toInt())
            } else {
                canvas.save()
            }

            for (stroke in layer.strokes) {
                drawStroke(canvas, stroke)
            }
            if (liveStroke != null && liveStroke.layerId == layer.id) {
                drawLiveStroke(canvas, liveStroke)
            }

            canvas.restoreToCount(saveCount)
        }
    }

    fun drawStroke(canvas: Canvas, stroke: Stroke) {
        if (stroke.points.isEmpty()) return
        val path = pathCache.getOrPut(stroke.id) { buildPath(stroke) }
        configurePaint(stroke.brush, averagePressure(stroke.points))
        if (stroke.points.size == 1) {
            val point = stroke.points.first()
            val radius = effectiveWidth(stroke.brush, point.pressure) / 2f
            canvas.drawCircle(point.x, point.y, radius, paintFor(stroke.brush))
            return
        }
        canvas.drawPath(path, paint)
    }

    fun drawLiveStroke(canvas: Canvas, live: LiveStroke) {
        if (live.points.isEmpty()) return
        val path = buildPath(live.points)
        configurePaint(live.brush, averagePressure(live.points))
        if (live.points.size == 1) {
            val point = live.points.first()
            canvas.drawCircle(point.x, point.y, effectiveWidth(live.brush, point.pressure) / 2f, paintFor(live.brush))
            return
        }
        canvas.drawPath(path, paint)
    }

    private fun buildPath(stroke: Stroke): Path = buildPath(stroke.points)

    private fun buildPath(points: List<StrokePoint>): Path {
        val path = Path()
        if (points.size < 2) return path
        val segments = Smoothing.toSegments(points)
        if (segments.isEmpty()) return path
        path.moveTo(segments.first().start.x, segments.first().start.y)
        for (segment in segments) {
            path.cubicTo(
                segment.control1.x,
                segment.control1.y,
                segment.control2.x,
                segment.control2.y,
                segment.end.x,
                segment.end.y,
            )
        }
        return path
    }

    private fun configurePaint(brush: BrushSpec, pressure: Float) {
        paint.color = brush.colorArgb
        paint.alpha = (brush.opacity.coerceIn(0f, 1f) * baseAlpha(brush.type) * 255).toInt()
        paint.strokeWidth = effectiveWidth(brush, pressure)
        paint.strokeCap = if (brush.type == BrushType.MARKER) Paint.Cap.SQUARE else Paint.Cap.ROUND
        // BlendMode on Paint is API 29+; older devices need the legacy Xfermode path.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            paint.blendMode = if (brush.type == BrushType.ERASER) BlendMode.CLEAR else BlendMode.SRC_OVER
        } else {
            paint.xfermode = if (brush.type == BrushType.ERASER) {
                PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            } else {
                null
            }
        }
        paint.style = Paint.Style.STROKE
    }

    private fun paintFor(brush: BrushSpec): Paint {
        configurePaint(brush, 1f)
        return paint.apply { style = Paint.Style.FILL }
    }

    private fun baseAlpha(type: BrushType): Float = when (type) {
        BrushType.PENCIL -> 0.82f
        BrushType.PEN -> 1f
        BrushType.MARKER -> 0.42f
        BrushType.ERASER -> 1f
    }

    /** Stylus pressure widens the line; touch input reports 1f and keeps the nominal width. */
    fun effectiveWidth(brush: BrushSpec, pressure: Float): Float {
        val clamped = pressure.coerceIn(0f, 1f)
        val pressureFactor = if (brush.type == BrushType.ERASER) 1f else 0.45f + 0.55f * clamped
        return (brush.widthPx * pressureFactor).coerceAtLeast(0.8f)
    }

    private fun averagePressure(points: List<StrokePoint>): Float {
        if (points.isEmpty()) return 1f
        var total = 0f
        for (point in points) total += point.pressure.coerceIn(0f, 1f)
        return total / points.size
    }

    companion object {
        fun colorToArgb(color: ComposeColor): Int = color.toArgb()

        fun contrastInk(backgroundArgb: Int): Int {
            val luminance = (0.299f * Color.red(backgroundArgb) + 0.587f * Color.green(backgroundArgb) + 0.114f * Color.blue(backgroundArgb)) / 255f
            return if (luminance > 0.6f) 0xFF1D1D1F.toInt() else 0xFFF5F5F5.toInt()
        }
    }
}

/** The stroke currently being drawn; immutable snapshot so redraws stay predictable. */
data class LiveStroke(
    val layerId: Long,
    val brush: BrushSpec,
    val points: List<StrokePoint>,
) {
    fun withPoint(point: StrokePoint): LiveStroke = copy(points = points + point)
}
