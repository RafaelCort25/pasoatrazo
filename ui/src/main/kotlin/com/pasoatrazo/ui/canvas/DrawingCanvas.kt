package com.pasoatrazo.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.toSize
import com.pasoatrazo.domain.model.GuidePath
import kotlin.math.abs

/**
 * The drawing surface.
 *
 * Gesture model: one pointer draws; two or more pointers pan/zoom (and rotate only when the user
 * enabled rotation). The decision is made once per gesture, so a stroke never turns into a zoom
 * halfway through a line.
 *
 * Everything that changes while drawing is read inside the draw lambda, which keeps the cost of a
 * stroke at "redraw one canvas" instead of "recompose the screen".
 */
@Composable
fun DrawingCanvas(
    session: DrawingSession,
    modifier: Modifier = Modifier,
    canvasDescription: String,
    guides: List<GuidePath> = emptyList(),
    guideColor: Color = Color.Unspecified,
    enableRotation: Boolean = false,
) {
    Canvas(
        modifier = modifier
            .semantics { contentDescription = canvasDescription }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    var drawing = false
                    var transforming = false
                    var stylusActive = first.type == PointerType.Stylus

                    fun toDocument(position: Offset): Offset =
                        session.documentPoint(position, size.toSize())

                    fun appendSample(change: PointerInputChange) {
                        val pressure = pressureOf(change)
                        // Historical samples recover the detail lost between input frames.
                        change.historical.forEach { historical ->
                            session.appendStrokePoint(toDocument(historical.position), pressure)
                        }
                        session.appendStrokePoint(toDocument(change.position), pressure)
                    }

                    fun beginStroke(change: PointerInputChange) {
                        drawing = true
                        session.startStroke(toDocument(change.position), pressureOf(change))
                        appendSample(change)
                    }

                    beginStroke(first)
                    first.consume()

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            if (drawing) {
                                session.endStroke()
                                drawing = false
                            }
                            transforming = true
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val rotation = event.calculateRotation()
                            if (zoom != 1f) session.zoom(zoom)
                            if (pan != Offset.Zero) session.pan(pan.x, pan.y)
                            if (enableRotation && abs(rotation) > 0.05f) session.rotate(rotation)
                            pressed.forEach { it.consume() }
                        } else if (!transforming) {
                            val change = pressed.first()
                            val isStylus = change.type == PointerType.Stylus
                            // Palm rejection: while the stylus draws, touch input is ignored.
                            if (stylusActive && !isStylus) {
                                change.consume()
                                continue
                            }
                            if (isStylus) stylusActive = true
                            if (!drawing) beginStroke(change) else appendSample(change)
                            change.consume()
                        }
                    }

                    if (drawing) session.endStroke()
                }
            },
    ) {
        @Suppress("UNUSED_VARIABLE")
        val renderVersion = session.renderVersion // subscribing the draw phase to committed edits
        val drawing = session.drawing
        val matrix = session.viewport.toMatrix(size, drawing.widthPx, drawing.heightPx)

        drawIntoCanvas { canvas -> canvas.nativeCanvas.drawColor(drawing.backgroundColorArgb) }

        // Guides sit under the strokes: the user traces over them instead of fighting them.
        if (guides.isNotEmpty() && session.showGuides) {
            GuidePainter.draw(
                scope = this,
                guides = guides,
                matrix = matrix,
                documentWidth = drawing.widthPx.toFloat(),
                documentHeight = drawing.heightPx.toFloat(),
                baseColor = if (guideColor == Color.Unspecified) Color(0xFF457B9D) else guideColor,
            )
        }

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val save = native.save()
            native.concat(matrix)
            session.renderer.drawLayers(native, drawing, session.liveStroke)
            native.restoreToCount(save)
        }
    }
}

private fun pressureOf(change: PointerInputChange): Float {
    val pressure = change.pressure
    // Some touch panels report 0; treat that as a nominal press instead of an invisible line.
    return if (pressure <= 0.01f) 1f else pressure
}
