package com.pasoatrazo.domain.canvas

import com.pasoatrazo.domain.model.StrokePoint
import kotlin.math.abs
import kotlin.math.hypot

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2): Vec2 = Vec2(x + other.x, y + other.y)

    operator fun minus(other: Vec2): Vec2 = Vec2(x - other.x, y - other.y)

    operator fun times(scale: Float): Vec2 = Vec2(x * scale, y * scale)

    fun distanceTo(other: Vec2): Float = hypot(x - other.x, y - other.y)
}

/** One cubic Bézier segment. Renderers convert these into Path segments. */
data class CubicSegment(
    val start: Vec2,
    val control1: Vec2,
    val control2: Vec2,
    val end: Vec2,
) {
    fun pointAt(t: Float): Vec2 {
        val clamped = t.coerceIn(0f, 1f)
        val u = 1f - clamped
        val a = u * u * u
        val b = 3f * u * u * clamped
        val c = 3f * u * clamped * clamped
        val d = clamped * clamped * clamped
        return Vec2(
            x = a * start.x + b * control1.x + c * control2.x + d * end.x,
            y = a * start.y + b * control1.y + c * control2.y + d * end.y,
        )
    }
}

data class Bounds(
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float,
) {
    val width: Float get() = maxX - minX
    val height: Float get() = maxY - minY
}

/**
 * Converts sampled points into smooth cubic segments using a uniform Catmull-Rom spline,
 * which is the cheapest way to get Bézier-quality curves without per-frame fitting.
 */
object Smoothing {
    /** Tension of 1.0 is the standard Catmull-Rom conversion; lower values flatten the curve. */
    const val DEFAULT_TENSION = 1f

    fun toSegments(
        points: List<StrokePoint>,
        closed: Boolean = false,
        tension: Float = DEFAULT_TENSION,
    ): List<CubicSegment> {
        val vectors = points.map { Vec2(it.x, it.y) }
        return toSegmentsFromVectors(vectors, closed, tension)
    }

    fun toSegmentsFromVectors(
        points: List<Vec2>,
        closed: Boolean = false,
        tension: Float = DEFAULT_TENSION,
    ): List<CubicSegment> {
        if (points.size < 2) return emptyList()

        if (points.size == 2 && !closed) {
            val start = points[0]
            val end = points[1]
            val delta = end - start
            return listOf(
                CubicSegment(
                    start = start,
                    control1 = start + delta * (1f / 3f),
                    control2 = start + delta * (2f / 3f),
                    end = end,
                ),
            )
        }

        val count = if (closed) points.size else points.size - 1
        val segments = ArrayList<CubicSegment>(count)
        val scale = tension / 6f

        for (index in 0 until count) {
            val p0 = neighbour(points, index - 1, closed)
            val p1 = points[index]
            val p2 = points[(index + 1) % points.size]
            val p3 = neighbour(points, index + 2, closed)

            segments += CubicSegment(
                start = p1,
                control1 = p1 + (p2 - p0) * scale,
                control2 = p2 - (p3 - p1) * scale,
                end = p2,
            )
        }
        return segments
    }

    private fun neighbour(points: List<Vec2>, index: Int, closed: Boolean): Vec2 {
        val size = points.size
        return when {
            closed -> points[((index % size) + size) % size]
            index < 0 -> points.first()
            index >= size -> points.last()
            else -> points[index]
        }
    }

    fun bounds(points: List<StrokePoint>): Bounds? {
        if (points.isEmpty()) return null
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (point in points) {
            if (point.x < minX) minX = point.x
            if (point.y < minY) minY = point.y
            if (point.x > maxX) maxX = point.x
            if (point.y > maxY) maxY = point.y
        }
        return Bounds(minX, minY, maxX, maxY)
    }

    /**
     * Ramer-Douglas-Peucker. Applied when a stroke ends so long drawings stay small on disk
     * and cheap to redraw, without visible loss for hand-drawn input.
     */
    fun simplify(points: List<StrokePoint>, tolerance: Float): List<StrokePoint> {
        if (points.size <= 2 || tolerance <= 0f) return points

        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.size - 1] = true
        simplifySection(points, 0, points.size - 1, tolerance, keep)

        val result = ArrayList<StrokePoint>(points.size)
        for (index in points.indices) {
            if (keep[index]) result += points[index]
        }
        return result
    }

    private fun simplifySection(
        points: List<StrokePoint>,
        first: Int,
        last: Int,
        tolerance: Float,
        keep: BooleanArray,
    ) {
        if (last <= first + 1) return

        var maxDistance = 0f
        var farthest = -1
        val start = points[first]
        val end = points[last]

        for (index in first + 1 until last) {
            val distance = perpendicularDistance(points[index], start, end)
            if (distance > maxDistance) {
                maxDistance = distance
                farthest = index
            }
        }

        if (maxDistance > tolerance && farthest > 0) {
            keep[farthest] = true
            simplifySection(points, first, farthest, tolerance, keep)
            simplifySection(points, farthest, last, tolerance, keep)
        }
    }

    private fun perpendicularDistance(point: StrokePoint, start: StrokePoint, end: StrokePoint): Float {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val lengthSquared = dx * dx + dy * dy
        if (lengthSquared <= 1e-6f) {
            return hypot(point.x - start.x, point.y - start.y)
        }
        val t = ((point.x - start.x) * dx + (point.y - start.y) * dy) / lengthSquared
        val clamped = t.coerceIn(0f, 1f)
        val projX = start.x + clamped * dx
        val projY = start.y + clamped * dy
        return hypot(point.x - projX, point.y - projY)
    }

    /** Total polyline length, used to drop accidental taps and to size markers. */
    fun length(points: List<StrokePoint>): Float {
        if (points.size < 2) return 0f
        var total = 0f
        for (index in 1 until points.size) {
            total += abs(hypot(points[index].x - points[index - 1].x, points[index].y - points[index - 1].y))
        }
        return total
    }
}
