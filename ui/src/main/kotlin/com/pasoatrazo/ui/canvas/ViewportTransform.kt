package com.pasoatrazo.ui.canvas

import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Maps document pixels to screen pixels for pan, zoom and optional rotation.
 *
 * A single [Matrix] is used for drawing *and* for hit-testing input, which guarantees that what
 * the user touches is exactly what is painted — the classic source of offset bugs in canvases.
 */
data class ViewportTransform(
    val userScale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotationDegrees: Float = 0f,
) {
    fun withPan(panX: Float, panY: Float): ViewportTransform =
        copy(offsetX = offsetX + panX, offsetY = offsetY + panY)

    fun withZoom(factor: Float): ViewportTransform =
        copy(userScale = (userScale * factor).coerceIn(MIN_ZOOM, MAX_ZOOM))

    fun withRotation(deltaDegrees: Float): ViewportTransform =
        copy(rotationDegrees = (rotationDegrees + deltaDegrees) % 360f)

    fun resetView(): ViewportTransform = ViewportTransform()

    val isIdentity: Boolean
        get() = userScale == 1f && offsetX == 0f && offsetY == 0f && rotationDegrees == 0f

    fun toMatrix(viewport: Size, documentWidth: Int, documentHeight: Int): Matrix {
        val scale = scaleFor(viewport, documentWidth, documentHeight)
        return Matrix().apply {
            postTranslate(-documentWidth / 2f, -documentHeight / 2f)
            postScale(scale, scale)
            postRotate(rotationDegrees)
            postTranslate(viewport.width / 2f + offsetX, viewport.height / 2f + offsetY)
        }
    }

    /** Document pixels per screen pixel, including the fit-to-window base scale. */
    fun scaleFor(viewport: Size, documentWidth: Int, documentHeight: Int): Float {
        if (documentWidth <= 0 || documentHeight <= 0) return 1f
        val fit = min(
            viewport.width / documentWidth.toFloat(),
            viewport.height / documentHeight.toFloat(),
        ) * FIT_PADDING
        return max(fit, 0.0001f) * userScale
    }

    fun screenToDocument(
        point: Offset,
        viewport: Size,
        documentWidth: Int,
        documentHeight: Int,
    ): Offset {
        val matrix = toMatrix(viewport, documentWidth, documentHeight)
        val inverse = Matrix()
        if (!matrix.invert(inverse)) return Offset.Zero
        val values = FloatArray(2).also { array ->
            // mapPoints needs the source values first.
            array[0] = point.x
            array[1] = point.y
        }
        inverse.mapPoints(values)
        return Offset(values[0], values[1])
    }

    /** Screen-space radius of one document pixel, used to keep brush size visually constant. */
    fun documentToScreenRadius(documentRadius: Float, viewport: Size, documentWidth: Int, documentHeight: Int): Float =
        documentRadius * scaleFor(viewport, documentWidth, documentHeight)

    companion object {
        const val MIN_ZOOM = 0.5f
        const val MAX_ZOOM = 12f

        /** Small breathing room around the document so edges are never clipped. */
        const val FIT_PADDING = 0.94f
    }
}

/** Rounds the viewport transform to whole pixels for crisp rendering at scale 1. */
fun ViewportTransform.snappedForDrawing(viewport: Size, documentWidth: Int, documentHeight: Int): Matrix {
    val matrix = toMatrix(viewport, documentWidth, documentHeight)
    val values = FloatArray(9)
    matrix.getValues(values)
    values[Matrix.MTRANS_X] = values[Matrix.MTRANS_X].roundToInt().toFloat()
    values[Matrix.MTRANS_Y] = values[Matrix.MTRANS_Y].roundToInt().toFloat()
    return Matrix().also { it.setValues(values) }
}
