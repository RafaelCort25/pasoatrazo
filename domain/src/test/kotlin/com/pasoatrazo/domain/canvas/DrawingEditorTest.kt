package com.pasoatrazo.domain.canvas

import com.google.common.truth.Truth.assertThat
import com.pasoatrazo.domain.model.BrushSpec
import com.pasoatrazo.domain.model.Drawing
import com.pasoatrazo.domain.model.Stroke
import com.pasoatrazo.domain.model.StrokePoint
import org.junit.Test

class DrawingEditorTest {

    private fun stroke(
        id: Long,
        layerId: Long,
        vararg coordinates: FloatArray,
    ): Stroke = Stroke(
        id = id,
        layerId = layerId,
        brush = BrushSpec(),
        points = coordinates.map { StrokePoint(it[0], it[1]) },
    )

    private fun newEditor(): DrawingEditor = DrawingEditor(Drawing.empty(now = 1L))

    @Test
    fun `new drawing starts with three layers and no history`() {
        val editor = newEditor()

        assertThat(editor.drawing.layers).hasSize(3)
        assertThat(editor.canUndo).isFalse()
        assertThat(editor.canRedo).isFalse()
    }

    @Test
    fun `adding a stroke can be undone and redone`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.first().id

        assertThat(editor.addStroke(stroke(1L, layerId, floatArrayOf(1f, 1f), floatArrayOf(2f, 2f)))).isTrue()
        assertThat(editor.drawing.strokeCount).isEqualTo(1)

        assertThat(editor.undo()).isTrue()
        assertThat(editor.drawing.strokeCount).isEqualTo(0)

        assertThat(editor.redo()).isTrue()
        assertThat(editor.drawing.strokeCount).isEqualTo(1)
    }

    @Test
    fun `undo history is unbounded and every step can be walked back`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.first().id
        repeat(250) { index ->
            editor.addStroke(
                stroke(index.toLong(), layerId, floatArrayOf(index.toFloat(), 0f), floatArrayOf(index.toFloat(), 5f)),
            )
        }

        assertThat(editor.drawing.strokeCount).isEqualTo(250)

        repeat(250) { assertThat(editor.undo()).isTrue() }
        assertThat(editor.drawing.strokeCount).isEqualTo(0)
        assertThat(editor.canUndo).isFalse()

        repeat(250) { assertThat(editor.redo()).isTrue() }
        assertThat(editor.drawing.strokeCount).isEqualTo(250)
    }

    @Test
    fun `a new edit clears the redo stack`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.first().id
        editor.addStroke(stroke(1L, layerId, floatArrayOf(0f, 0f), floatArrayOf(1f, 1f)))
        editor.undo()

        editor.addStroke(stroke(2L, layerId, floatArrayOf(2f, 2f), floatArrayOf(3f, 3f)))

        assertThat(editor.canRedo).isFalse()
        assertThat(editor.drawing.strokeCount).isEqualTo(1)
    }

    @Test
    fun `clearing a layer restores its strokes on undo`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.first().id
        editor.addStroke(stroke(1L, layerId, floatArrayOf(0f, 0f), floatArrayOf(1f, 1f)))
        editor.addStroke(stroke(2L, layerId, floatArrayOf(2f, 2f), floatArrayOf(3f, 3f)))

        assertThat(editor.clearLayer(layerId)).isTrue()
        assertThat(editor.drawing.strokeCount).isEqualTo(0)

        assertThat(editor.undo()).isTrue()
        assertThat(editor.drawing.strokeCount).isEqualTo(2)
    }

    @Test
    fun `clearing an empty layer is a no-op and records no history`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.first().id
        val undoBefore = editor.undoCount

        assertThat(editor.clearLayer(layerId)).isFalse()
        assertThat(editor.undoCount).isEqualTo(undoBefore)
    }

    @Test
    fun `layer visibility and opacity are reversible`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.first().id

        editor.setLayerVisible(layerId, false)
        assertThat(editor.drawing.layer(layerId)!!.visible).isFalse()
        editor.undo()
        assertThat(editor.drawing.layer(layerId)!!.visible).isTrue()

        editor.setLayerOpacity(layerId, 0.25f)
        assertThat(editor.drawing.layer(layerId)!!.opacity).isWithin(1e-4f).of(0.25f)
        editor.undo()
        assertThat(editor.drawing.layer(layerId)!!.opacity).isWithin(1e-4f).of(1f)
    }

    @Test
    fun `layers can be added up to the cap and removed down to the minimum`() {
        val editor = newEditor()

        while (editor.drawing.layers.size < Drawing.MAX_LAYERS) {
            assertThat(editor.addLayer()).isNotNull()
        }
        assertThat(editor.addLayer()).isNull()

        repeat(Drawing.MAX_LAYERS - Drawing.MIN_LAYERS) {
            val victim = editor.drawing.layers.first().id
            assertThat(editor.removeLayer(victim)).isTrue()
        }
        assertThat(editor.drawing.layers).hasSize(Drawing.MIN_LAYERS)
        assertThat(editor.removeLayer(editor.drawing.layers.first().id)).isFalse()
    }

    @Test
    fun `removing a layer brings it back with its strokes on undo`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.last().id
        editor.addStroke(stroke(1L, layerId, floatArrayOf(0f, 0f), floatArrayOf(1f, 1f)))

        assertThat(editor.removeLayer(layerId)).isTrue()
        assertThat(editor.drawing.layer(layerId)).isNull()

        assertThat(editor.undo()).isTrue()
        assertThat(editor.drawing.layer(layerId)!!.strokes).hasSize(1)
    }

    @Test
    fun `stroke for an unknown layer is rejected`() {
        val editor = newEditor()

        assertThat(editor.addStroke(stroke(9L, 999L, floatArrayOf(0f, 0f), floatArrayOf(1f, 1f)))).isFalse()
        assertThat(editor.undoCount).isEqualTo(0)
    }

    @Test
    fun `empty strokes are rejected so stray taps never enter the model`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.first().id

        assertThat(editor.addStroke(Stroke(1L, layerId, BrushSpec(), emptyList()))).isFalse()
    }

    @Test
    fun `erasing a stroke can be undone`() {
        val editor = newEditor()
        val layerId = editor.drawing.layers.first().id
        editor.addStroke(stroke(7L, layerId, floatArrayOf(0f, 0f), floatArrayOf(1f, 1f)))

        assertThat(editor.eraseStroke(7L)).isTrue()
        assertThat(editor.drawing.strokeCount).isEqualTo(0)

        assertThat(editor.undo()).isTrue()
        assertThat(editor.drawing.strokeCount).isEqualTo(1)
    }
}
