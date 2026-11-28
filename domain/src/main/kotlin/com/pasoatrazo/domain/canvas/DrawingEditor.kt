package com.pasoatrazo.domain.canvas

import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Layer
import com.pasoatrazo.domain.model.Stroke

/** Every reversible edit is expressed as a command so undo never needs a bitmap snapshot. */
sealed interface CanvasCommand {
    fun apply(drawing: Drawing): Drawing

    data class InsertStroke(val stroke: Stroke) : CanvasCommand {
        override fun apply(drawing: Drawing): Drawing = drawing.insertStroke(stroke)
    }

    data class RemoveStroke(val stroke: Stroke) : CanvasCommand {
        override fun apply(drawing: Drawing): Drawing = drawing.removeStrokeById(stroke.id)
    }

    data class ReplaceLayerStrokes(val layerId: Long, val strokes: List<Stroke>) : CanvasCommand {
        override fun apply(drawing: Drawing): Drawing = drawing.replaceStrokes(layerId, strokes)
    }

    data class SetLayerVisible(val layerId: Long, val visible: Boolean) : CanvasCommand {
        override fun apply(drawing: Drawing): Drawing =
            drawing.updateLayer(layerId) { it.copy(visible = visible) }
    }

    data class SetLayerOpacity(val layerId: Long, val opacity: Float) : CanvasCommand {
        override fun apply(drawing: Drawing): Drawing =
            drawing.updateLayer(layerId) { it.copy(opacity = opacity.coerceIn(0f, 1f)) }
    }

    data class SetLayerName(val layerId: Long, val name: String) : CanvasCommand {
        override fun apply(drawing: Drawing): Drawing =
            drawing.updateLayer(layerId) { it.copy(name = name) }
    }

    data class InsertLayer(val layer: Layer, val index: Int) : CanvasCommand {
        override fun apply(drawing: Drawing): Drawing {
            if (drawing.layers.size >= Drawing.MAX_LAYERS) return drawing
            val target = index.coerceIn(0, drawing.layers.size)
            val layers = drawing.layers.toMutableList()
            layers.add(target, layer)
            return drawing.copy(layers = layers)
        }
    }

    data class RemoveLayer(val layer: Layer, val index: Int) : CanvasCommand {
        override fun apply(drawing: Drawing): Drawing {
            if (drawing.layers.size <= Drawing.MIN_LAYERS) return drawing
            return drawing.copy(layers = drawing.layers.filterNot { it.id == layer.id })
        }
    }
}

fun Drawing.updateLayer(layerId: Long, transform: (Layer) -> Layer): Drawing =
    copy(layers = layers.map { if (it.id == layerId) transform(it) else it })

fun Drawing.insertStroke(stroke: Stroke): Drawing =
    updateLayer(stroke.layerId) { layer -> layer.copy(strokes = layer.strokes + stroke) }

fun Drawing.removeStrokeById(strokeId: Long): Drawing =
    copy(
        layers = layers.map { layer ->
            if (layer.strokes.any { it.id == strokeId }) {
                layer.copy(strokes = layer.strokes.filterNot { it.id == strokeId })
            } else {
                layer
            }
        },
    )

fun Drawing.replaceStrokes(layerId: Long, strokes: List<Stroke>): Drawing =
    updateLayer(layerId) { it.copy(strokes = strokes) }

/**
 * Mutable editing session over an immutable [Drawing].
 *
 * Undo is stroke-based and therefore unbounded by design: the history only stores commands and
 * references to immutable strokes, so a long session costs a few hundred bytes per edit instead
 * of a full bitmap per step.
 */
class DrawingEditor(initial: Drawing) {

    private data class HistoryRecord(val forward: CanvasCommand, val backward: CanvasCommand)

    var drawing: Drawing = initial
        private set

    private val undoStack = ArrayDeque<HistoryRecord>()
    private val redoStack = ArrayDeque<HistoryRecord>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoCount: Int get() = undoStack.size
    val redoCount: Int get() = redoStack.size

    fun reset(newDrawing: Drawing) {
        drawing = newDrawing
        undoStack.clear()
        redoStack.clear()
    }

    fun addStroke(stroke: Stroke): Boolean {
        if (stroke.points.isEmpty()) return false
        if (drawing.layer(stroke.layerId) == null) return false
        execute(CanvasCommand.InsertStroke(stroke), CanvasCommand.RemoveStroke(stroke))
        return true
    }

    fun eraseStroke(strokeId: Long): Boolean {
        val stroke = drawing.layers.asSequence()
            .flatMap { it.strokes.asSequence() }
            .firstOrNull { it.id == strokeId } ?: return false
        execute(CanvasCommand.RemoveStroke(stroke), CanvasCommand.InsertStroke(stroke))
        return true
    }

    fun clearLayer(layerId: Long): Boolean {
        val layer = drawing.layer(layerId) ?: return false
        if (layer.strokes.isEmpty()) return false
        execute(
            CanvasCommand.ReplaceLayerStrokes(layerId, emptyList()),
            CanvasCommand.ReplaceLayerStrokes(layerId, layer.strokes),
        )
        return true
    }

    fun setLayerVisible(layerId: Long, visible: Boolean): Boolean {
        val layer = drawing.layer(layerId) ?: return false
        if (layer.visible == visible) return false
        execute(
            CanvasCommand.SetLayerVisible(layerId, visible),
            CanvasCommand.SetLayerVisible(layerId, !visible),
        )
        return true
    }

    fun setLayerOpacity(layerId: Long, opacity: Float): Boolean {
        val layer = drawing.layer(layerId) ?: return false
        val clamped = opacity.coerceIn(0f, 1f)
        if (layer.opacity == clamped) return false
        execute(
            CanvasCommand.SetLayerOpacity(layerId, clamped),
            CanvasCommand.SetLayerOpacity(layerId, layer.opacity),
        )
        return true
    }

    fun renameLayer(layerId: Long, name: String): Boolean {
        val layer = drawing.layer(layerId) ?: return false
        if (layer.name == name) return false
        execute(
            CanvasCommand.SetLayerName(layerId, name),
            CanvasCommand.SetLayerName(layerId, layer.name),
        )
        return true
    }

    /** Adds a transparent layer above the current ones. Returns the new layer id, or null at the cap. */
    fun addLayer(name: String = ""): Long? {
        if (drawing.layers.size >= Drawing.MAX_LAYERS) return null
        val id = (drawing.layers.maxOfOrNull { it.id } ?: 0L) + 1L
        val layer = Layer(id = id, name = name)
        execute(
            CanvasCommand.InsertLayer(layer, drawing.layers.size),
            CanvasCommand.RemoveLayer(layer, drawing.layers.size),
        )
        return id
    }

    fun removeLayer(layerId: Long): Boolean {
        if (drawing.layers.size <= Drawing.MIN_LAYERS) return false
        val index = drawing.layers.indexOfFirst { it.id == layerId }
        if (index < 0) return false
        val layer = drawing.layers[index]
        execute(
            CanvasCommand.RemoveLayer(layer, index),
            CanvasCommand.InsertLayer(layer, index),
        )
        return true
    }

    fun undo(): Boolean {
        val record = undoStack.removeLastOrNull() ?: return false
        drawing = record.backward.apply(drawing)
        redoStack.addLast(record)
        return true
    }

    fun redo(): Boolean {
        val record = redoStack.removeLastOrNull() ?: return false
        drawing = record.forward.apply(drawing)
        undoStack.addLast(record)
        return true
    }

    private fun execute(forward: CanvasCommand, backward: CanvasCommand) {
        drawing = forward.apply(drawing)
        undoStack.addLast(HistoryRecord(forward, backward))
        redoStack.clear()
    }
}
