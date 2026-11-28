package com.pasoatrazo.domain.canvas

import com.google.common.truth.Truth.assertThat
import com.pasoatrazo.domain.model.StrokePoint
import org.junit.Test

class SmoothingTest {

    private fun points(vararg coordinates: FloatArray): List<StrokePoint> =
        coordinates.map { StrokePoint(it[0], it[1]) }

    @Test
    fun `two points produce one straight segment`() {
        val segments = Smoothing.toSegments(points(floatArrayOf(0f, 0f), floatArrayOf(10f, 10f)))

        assertThat(segments).hasSize(1)
        assertThat(segments[0].start).isEqualTo(Vec2(0f, 0f))
        assertThat(segments[0].end).isEqualTo(Vec2(10f, 10f))
        // Control points split the line into thirds for a two-point stroke.
        assertThat(segments[0].control1.x).isWithin(1e-4f).of(10f / 3f)
    }

    @Test
    fun `open polyline produces points minus one segments`() {
        val segments = Smoothing.toSegments(
            points(
                floatArrayOf(0f, 0f),
                floatArrayOf(10f, 0f),
                floatArrayOf(20f, 5f),
                floatArrayOf(30f, 5f),
            ),
        )

        assertThat(segments).hasSize(3)
        assertThat(segments.first().start).isEqualTo(Vec2(0f, 0f))
        assertThat(segments.last().end).isEqualTo(Vec2(30f, 5f))
    }

    @Test
    fun `closed polyline wraps and produces one segment per point`() {
        val segments = Smoothing.toSegments(
            points(
                floatArrayOf(0f, 0f),
                floatArrayOf(10f, 0f),
                floatArrayOf(10f, 10f),
            ),
            closed = true,
        )

        assertThat(segments).hasSize(3)
        assertThat(segments.last().end).isEqualTo(Vec2(0f, 0f))
    }

    @Test
    fun `single point yields no segments`() {
        assertThat(Smoothing.toSegments(points(floatArrayOf(5f, 5f)))).isEmpty()
    }

    @Test
    fun `curves stay near the sampled points`() {
        val sampled = points(
            floatArrayOf(0f, 0f),
            floatArrayOf(50f, 40f),
            floatArrayOf(100f, 0f),
        )
        val segment = Smoothing.toSegments(sampled)[1]

        assertThat(segment.pointAt(0f)).isEqualTo(Vec2(50f, 40f))
        assertThat(segment.pointAt(1f)).isEqualTo(Vec2(100f, 0f))
    }

    @Test
    fun `simplify removes redundant collinear points but keeps the ends`() {
        val straight = points(
            floatArrayOf(0f, 0f),
            floatArrayOf(10f, 0f),
            floatArrayOf(20f, 0f),
            floatArrayOf(30f, 0f),
            floatArrayOf(40f, 0f),
        )

        val simplified = Smoothing.simplify(straight, tolerance = 0.5f)

        assertThat(simplified).hasSize(2)
        assertThat(simplified.first()).isEqualTo(straight.first())
        assertThat(simplified.last()).isEqualTo(straight.last())
    }

    @Test
    fun `simplify keeps a corner that exceeds the tolerance`() {
        val corner = points(
            floatArrayOf(0f, 0f),
            floatArrayOf(20f, 20f),
            floatArrayOf(40f, 0f),
        )

        assertThat(Smoothing.simplify(corner, tolerance = 1f)).hasSize(3)
    }

    @Test
    fun `bounds cover every point`() {
        val bounds = Smoothing.bounds(
            points(
                floatArrayOf(-5f, 3f),
                floatArrayOf(10f, 30f),
                floatArrayOf(2f, -7f),
            ),
        )

        assertThat(bounds).isNotNull()
        assertThat(bounds!!.minX).isEqualTo(-5f)
        assertThat(bounds.maxX).isEqualTo(10f)
        assertThat(bounds.minY).isEqualTo(-7f)
        assertThat(bounds.maxY).isEqualTo(30f)
    }

    @Test
    fun `length sums the polyline distance`() {
        val distance = Smoothing.length(
            points(
                floatArrayOf(0f, 0f),
                floatArrayOf(3f, 4f),
                floatArrayOf(3f, 14f),
            ),
        )

        assertThat(distance).isWithin(1e-3f).of(15f)
    }
}
