package com.pasoatrazo.domain.model

import kotlinx.serialization.Serializable

/**
 * A single sampled point of a stroke, in document coordinates (pixels of the drawing canvas).
 *
 * [pressure] is normalised to 0..1. Touch input without pressure support reports 1f.
 */
@Serializable
data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f,
) {
    fun sanitized(): StrokePoint = copy(pressure = pressure.coerceIn(0f, 1f))
}

@Serializable
enum class BrushType {
    PENCIL,
    PEN,
    MARKER,
    ERASER,
}

/**
 * Everything needed to render one stroke. Kept immutable so strokes can be shared between
 * the live drawing, the undo history and the on-disk representation without copying.
 */
@Serializable
data class BrushSpec(
    val type: BrushType = BrushType.PEN,
    val colorArgb: Int = DEFAULT_INK,
    val widthPx: Float = 6f,
    val opacity: Float = 1f,
) {
    fun sanitized(): BrushSpec = copy(
        widthPx = widthPx.coerceIn(MIN_WIDTH_PX, MAX_WIDTH_PX),
        opacity = opacity.coerceIn(0f, 1f),
    )

    companion object {
        const val MIN_WIDTH_PX = 1f
        const val MAX_WIDTH_PX = 96f

        /** Near-black that stays readable on white and does not glare on dark canvases. */
        const val DEFAULT_INK = 0xFF202124.toInt()
    }
}

@Serializable
data class Stroke(
    val id: Long,
    val layerId: Long,
    val brush: BrushSpec,
    val points: List<StrokePoint>,
) {
    val isEraser: Boolean get() = brush.type == BrushType.ERASER

    val isEmpty: Boolean get() = points.isEmpty()
}

@Serializable
data class Layer(
    val id: Long,
    val name: String,
    val visible: Boolean = true,
    val opacity: Float = 1f,
    val strokes: List<Stroke> = emptyList(),
) {
    fun sanitized(): Layer = copy(opacity = opacity.coerceIn(0f, 1f))
}

/**
 * A whole drawing document. Strokes are stored per layer and never rasterised in the model,
 * which is what makes unlimited undo and re-editing cheap.
 */
@Serializable
data class Drawing(
    val id: Long = 0L,
    val title: String = "",
    val widthPx: Int = DEFAULT_CANVAS_WIDTH,
    val heightPx: Int = DEFAULT_CANVAS_HEIGHT,
    val backgroundColorArgb: Int = DEFAULT_PAPER,
    val layers: List<Layer> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val strokeCount: Int get() = layers.sumOf { it.strokes.size }

    fun layer(layerId: Long): Layer? = layers.firstOrNull { it.id == layerId }

    companion object {
        const val DEFAULT_CANVAS_WIDTH = 2048
        const val DEFAULT_CANVAS_HEIGHT = 2048
        const val DEFAULT_PAPER = 0xFFFFFFFF.toInt()
        const val MIN_LAYERS = 1
        const val MAX_LAYERS = 6

        /** New documents start with three layers, the minimum the product promises. */
        const val INITIAL_LAYERS = 3

        fun empty(
            title: String = "",
            widthPx: Int = DEFAULT_CANVAS_WIDTH,
            heightPx: Int = DEFAULT_CANVAS_HEIGHT,
            now: Long = 0L,
        ): Drawing {
            val layers = (0 until INITIAL_LAYERS).map { index ->
                // Blank names are rendered as a localised "Layer N" by the UI.
                Layer(id = index + 1L, name = "")
            }
            return Drawing(
                title = title,
                widthPx = widthPx,
                heightPx = heightPx,
                layers = layers,
                createdAt = now,
                updatedAt = now,
            )
        }
    }
}
