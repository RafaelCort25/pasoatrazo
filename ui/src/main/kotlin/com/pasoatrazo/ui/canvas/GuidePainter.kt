package com.pasoatrazo.ui.canvas

import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.pasoatrazo.domain.canvas.Smoothing
import com.pasoatrazo.domain.model.GuidePath
import com.pasoatrazo.domain.model.GuidePoint
import kotlin.math.min

/**
 * Draws the semi-transparent guide lines a lesson step shows under the user's stroke.
 *
 * Guides are authored in normalised 0..1 space so the same lesson looks identical on a phone and
 * on a tablet; they are mapped through the exact same viewport matrix as the drawing.
 */
object GuidePainter {

    fun draw(
        scope: DrawScope,
        guides: List<GuidePath>,
        matrix: Matrix,
        documentWidth: Float,
        documentHeight: Float,
        baseColor: Color,
    ) {
        if (documentWidth <= 0f || documentHeight <= 0f) return
        val minSide = min(documentWidth, documentHeight)
        val hairline = 1.5f

        for (guide in guides) {
            if (guide.points.size < 2) continue
            val path = buildScreenPath(guide, matrix, documentWidth, documentHeight) ?: continue
            val width = (guide.widthFraction * minSide).coerceAtLeast(hairline)
            val screenScale = screenScaleOf(matrix)
            val strokeWidth = (width * screenScale).coerceIn(hairline, 14f)
            val alpha = when (guide.role) {
                com.pasoatrazo.domain.model.GuideRole.MAIN -> 0.55f
                com.pasoatrazo.domain.model.GuideRole.ACCENT -> 0.42f
                com.pasoatrazo.domain.model.GuideRole.DETAIL -> 0.30f
            }

            scope.drawPath(
                path = path,
                color = baseColor.copy(alpha = alpha),
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    pathEffect = if (guide.role == com.pasoatrazo.domain.model.GuideRole.ACCENT) {
                        PathEffect.dashPathEffect(floatArrayOf(strokeWidth * 2.4f, strokeWidth * 1.8f))
                    } else {
                        null
                    },
                ),
            )
        }
    }

    private fun buildScreenPath(
        guide: GuidePath,
        matrix: Matrix,
        documentWidth: Float,
        documentHeight: Float,
    ): Path? {
        val raw = guide.points.map { GuidePoint(it.x * documentWidth, it.y * documentHeight) }
        val screenPoints = mapPoints(raw, matrix)
        if (screenPoints.size < 2) return null

        val segments = Smoothing.toSegmentsFromVectors(screenPoints, closed = guide.closed)
        if (segments.isEmpty()) return null

        return Path().apply {
            moveTo(segments.first().start.x, segments.first().start.y)
            segments.forEach { segment ->
                cubicTo(
                    segment.control1.x,
                    segment.control1.y,
                    segment.control2.x,
                    segment.control2.y,
                    segment.end.x,
                    segment.end.y,
                )
            }
            if (guide.closed) close()
        }
    }

    private fun mapPoints(points: List<GuidePoint>, matrix: Matrix): List<com.pasoatrazo.domain.canvas.Vec2> {
        if (points.isEmpty()) return emptyList()
        val values = FloatArray(points.size * 2)
        points.forEachIndexed { index, point ->
            values[index * 2] = point.x
            values[index * 2 + 1] = point.y
        }
        matrix.mapPoints(values)
        return List(points.size) { index ->
            com.pasoatrazo.domain.canvas.Vec2(values[index * 2], values[index * 2 + 1])
        }
    }

    private fun screenScaleOf(matrix: Matrix): Float {
        val values = FloatArray(9)
        matrix.getValues(values)
        val scaleX = values[Matrix.MSCALE_X]
        val skewY = values[Matrix.MSKEW_Y]
        return kotlin.math.hypot(scaleX, skewY).coerceAtLeast(0.0001f)
    }
}

private val Offset.isZero: Boolean get() = x == 0f && y == 0f
