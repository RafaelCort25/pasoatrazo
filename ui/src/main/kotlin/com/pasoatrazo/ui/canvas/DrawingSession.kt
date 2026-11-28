package com.pasoatrazo.ui.canvas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.pasoatrazo.domain.canvas.DrawingEditor
import com.pasoatrazo.domain.canvas.Smoothing
import com.pasoatrazo.domain.model.BrushSpec
import com.pasoatrazo.domain.model.BrushType
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Stroke
import com.pasoatrazo.domain.model.StrokePoint
import com.pasoatrazo.ui.canvas.LiveStroke

/**
 * Mutable state of one drawing session.
 *
 * All frequently-changing values live in Compose snapshot state that is read **only inside the
 * draw lambda** (see [DrawingCanvas]), so tracing a stroke invalidates the draw phase and never
 * recomposes the screen around it. That is what keeps a 60 fps stroke cheap.
 */
class DrawingSession(initial: Drawing) {

    val editor = DrawingEditor(initial)
    val renderer = StrokeRenderer()

    var viewport by mutableStateOf(ViewportTransform())
        private set

    var title by mutableStateOf(initial.title)
        private set

    var brush by mutableStateOf(BrushSpec())
        private set

    var activeLayerId by mutableStateOf(initial.layers.lastOrNull()?.id ?: 0L)
        private set

    var rotationEnabled by mutableStateOf(false)
        private set

    var showGuides by mutableStateOf(true)
        private set

    var liveStroke by mutableStateOf<LiveStroke?>(null)
        private set

    /** Bumped whenever the committed drawing changes, to trigger a redraw. */
    var renderVersion by mutableIntStateOf(0)
        private set

    var undoAvailable by mutableStateOf(false)
        private set

    var redoAvailable by mutableStateOf(false)
        private set

    var layerCount by mutableIntStateOf(initial.layers.size)
        private set

    var isDirty by mutableStateOf(false)
        private set

    /** Invoked after every committed edit; the editor view model uses it to debounce autosave. */
    var onCommittedChange: (() -> Unit)? = null

    val drawing: Drawing get() = editor.drawing

    val canUndo: Boolean get() = editor.canUndo
    val canRedo: Boolean get() = editor.canRedo

    private var strokeCounter: Long = 0L

    fun rename(newTitle: String) {
        title = newTitle
        isDirty = true
    }

    fun load(newDrawing: Drawing) {
        editor.reset(newDrawing)
        title = newDrawing.title
        activeLayerId = newDrawing.layers.lastOrNull()?.id ?: 0L
        viewport = ViewportTransform()
        renderer.clearCache()
        liveStroke = null
        bump()
    }

    fun applyBrush(newBrush: BrushSpec) {
        brush = newBrush.sanitized()
    }

    fun chooseBrushType(type: BrushType) {
        brush = brush.copy(type = type, widthPx = defaultWidthFor(type))
    }

    fun selectLayer(layerId: Long) {
        if (drawing.layer(layerId) != null) activeLayerId = layerId
    }

    fun configureRotation(enabled: Boolean) {
        rotationEnabled = enabled
        if (!enabled && viewport.rotationDegrees != 0f) {
            viewport = viewport.copy(rotationDegrees = 0f)
        }
    }

    fun configureGuides(visible: Boolean) {
        showGuides = visible
    }

    fun pan(panX: Float, panY: Float) {
        viewport = viewport.withPan(panX, panY)
    }

    fun zoom(factor: Float) {
        viewport = viewport.withZoom(factor)
    }

    fun rotate(deltaDegrees: Float) {
        if (rotationEnabled) viewport = viewport.withRotation(deltaDegrees)
    }

    fun resetView() {
        viewport = ViewportTransform()
    }

    fun startStroke(documentPoint: Offset, pressure: Float) {
        val layer = drawing.layer(activeLayerId) ?: return
        if (!layer.visible) return
        strokeCounter += 1
        liveStroke = LiveStroke(
            layerId = layer.id,
            brush = brush,
            points = listOf(StrokePoint(documentPoint.x, documentPoint.y, pressure)),
        )
    }

    fun appendStrokePoint(documentPoint: Offset, pressure: Float) {
        val current = liveStroke ?: return
        val last = current.points.lastOrNull()
        // Drop sub-pixel duplicates: they add storage and nothing visible.
        if (last != null && kotlin.math.abs(last.x - documentPoint.x) < 0.35f &&
            kotlin.math.abs(last.y - documentPoint.y) < 0.35f
        ) {
            return
        }
        liveStroke = current.withPoint(StrokePoint(documentPoint.x, documentPoint.y, pressure))
        // Live stroke state already triggers a redraw through snapshot state.
    }

    fun endStroke() {
        val current = liveStroke ?: return
        liveStroke = null
        if (current.points.isEmpty()) return

        val simplified = if (current.points.size > 3) {
            Smoothing.simplify(current.points, tolerance = simplifyTolerance(current.brush))
        } else {
            current.points
        }

        val stroke = Stroke(
            id = nextStrokeId(),
            layerId = current.layerId,
            brush = current.brush,
            points = simplified,
        )
        if (editor.addStroke(stroke)) {
            isDirty = true
            bump()
        }
    }

    fun cancelStroke() {
        liveStroke = null
        bump()
    }

    fun undo() {
        if (editor.undo()) {
            isDirty = true
            bump()
        }
    }

    fun redo() {
        if (editor.redo()) {
            isDirty = true
            bump()
        }
    }

    fun clearActiveLayer() {
        if (editor.clearLayer(activeLayerId)) {
            isDirty = true
            bump()
        }
    }

    fun addLayer(): Long? {
        val id = editor.addLayer()
        if (id != null) {
            activeLayerId = id
            isDirty = true
            bump()
        }
        return id
    }

    fun removeLayer(layerId: Long) {
        if (editor.removeLayer(layerId)) {
            if (activeLayerId == layerId) {
                activeLayerId = drawing.layers.lastOrNull()?.id ?: 0L
            }
            isDirty = true
            bump()
        }
    }

    fun updateLayerVisibility(layerId: Long, visible: Boolean) {
        if (editor.setLayerVisible(layerId, visible)) {
            isDirty = true
            bump()
        }
    }

    fun updateLayerOpacity(layerId: Long, opacity: Float) {
        if (editor.setLayerOpacity(layerId, opacity)) {
            isDirty = true
            bump()
        }
    }

    fun markSaved() {
        isDirty = false
    }

    fun documentPoint(screenPoint: Offset, viewportSize: Size): Offset =
        viewport.screenToDocument(screenPoint, viewportSize, drawing.widthPx, drawing.heightPx)

    private fun bump() {
        renderVersion += 1
        undoAvailable = editor.canUndo
        redoAvailable = editor.canRedo
        layerCount = editor.drawing.layers.size
        onCommittedChange?.invoke()
    }

    private fun nextStrokeId(): Long {
        val maxExisting = drawing.layers.maxOfOrNull { layer ->
            layer.strokes.maxOfOrNull { it.id } ?: 0L
        } ?: 0L
        strokeCounter = maxOf(strokeCounter, maxExisting) + 1
        return strokeCounter
    }

    private fun simplifyTolerance(brush: BrushSpec): Float =
        (brush.widthPx * 0.08f).coerceIn(0.35f, 2.5f)

    companion object {
        fun defaultWidthFor(type: BrushType): Float = when (type) {
            BrushType.PENCIL -> 3f
            BrushType.PEN -> 6f
            BrushType.MARKER -> 22f
            BrushType.ERASER -> 28f
        }
    }
}
