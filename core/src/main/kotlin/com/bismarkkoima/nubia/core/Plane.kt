package com.bismarkkoima.nubia.core

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A single-channel float image, usually smaller than the photo it describes. */
class Plane(val w: Int, val h: Int, val v: FloatArray = FloatArray(w * h)) {

    /** Bilinear sample for pixel (x, y) of an image sized iw x ih. */
    fun at(x: Int, y: Int, iw: Int, ih: Int): Float {
        if (iw == w && ih == h) return v[y * w + x]
        val fx = ((x + .5f) * w / iw - .5f).coerceIn(0f, (w - 1).toFloat())
        val fy = ((y + .5f) * h / ih - .5f).coerceIn(0f, (h - 1).toFloat())
        val x0 = fx.toInt()
        val y0 = fy.toInt()
        val x1 = min(x0 + 1, w - 1)
        val y1 = min(y0 + 1, h - 1)
        val tx = fx - x0
        val a = v[y0 * w + x0] + (v[y0 * w + x1] - v[y0 * w + x0]) * tx
        val b = v[y1 * w + x0] + (v[y1 * w + x1] - v[y1 * w + x0]) * tx
        return a + (b - a) * (fy - y0)
    }

    /** Three box passes, close to a Gaussian blur of the given radius in pixels. */
    fun blurred(radius: Float): Plane {
        val r = max(1, (radius * .6f).roundToInt())
        var a = this
        repeat(3) { a = a.boxRowsTransposed(r).boxRowsTransposed(r) }
        return a
    }

    /** Box-blurs rows and writes the result transposed, so that two calls blur both axes. */
    private fun boxRowsTransposed(r: Int): Plane {
        val out = Plane(h, w)
        val norm = 1f / (2 * r + 1)
        parallelRows(h) { y ->
            val row = y * w
            var sum = 0f
            for (i in -r..r) sum += v[row + i.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                out.v[x * h + y] = sum * norm
                sum += v[row + min(x + r + 1, w - 1)] - v[row + max(x - r, 0)]
            }
        }
        return out
    }

    inline fun map(crossinline f: (Float) -> Float): Plane {
        val out = Plane(w, h)
        parallelRows(h) { y -> for (i in y * w until (y + 1) * w) out.v[i] = f(v[i]) }
        return out
    }
}

fun Image.lumaPlane(): Plane {
    val out = Plane(w, h)
    parallelRows(h) { y ->
        for (i in y * w until (y + 1) * w) {
            val p = px[i]
            out.v[i] = luma(((p shr 16) and 255) / 255f, ((p shr 8) and 255) / 255f, (p and 255) / 255f)
        }
    }
    return out
}

/** Luma blurred by [radius] (a fraction of the long side), computed on a copy at most [side] wide. */
fun Image.softLuma(radius: Float, side: Int = 512): Plane =
    fittedTo(side).let { it.lumaPlane().blurred(radius * it.maxSide) }

fun Image.softRgb(radius: Float, side: Int = 512): Array<Plane> {
    val s = fittedTo(side)
    return Array(3) { c ->
        val shift = 16 - 8 * c
        Plane(s.w, s.h, FloatArray(s.px.size) { ((s.px[it] shr shift) and 255) / 255f }).blurred(radius * s.maxSide)
    }
}

/** Paints soft strokes into a mask. An erasing stroke removes what came before it. */
fun strokeMask(strokes: List<Stroke>, iw: Int, ih: Int, base: Plane? = null, side: Int = 1024): Plane {
    val k = min(1f, side.toFloat() / max(iw, ih))
    val w = max(1, (iw * k).roundToInt())
    val h = max(1, (ih * k).roundToInt())
    val out = Plane(w, h)
    if (base != null) parallelRows(h) { y -> for (x in 0 until w) out.v[y * w + x] = base.at(x, y, w, h) }
    for (s in strokes) {
        val n = s.points.size / 2
        if (n == 0) continue
        val r = max(1f, s.size.coerceIn(0f, 1f) * max(w, h))
        // One buffer per stroke, so overlapping segments of a stroke do not build up.
        val cover = Plane(w, h)
        for (i in 0 until max(1, n - 1)) {
            val j = min(i + 1, n - 1)
            val ax = s.points[2 * i].coerceIn(-1f, 2f) * w
            val ay = s.points[2 * i + 1].coerceIn(-1f, 2f) * h
            val bx = s.points[2 * j].coerceIn(-1f, 2f) * w
            val by = s.points[2 * j + 1].coerceIn(-1f, 2f) * h
            val dx = bx - ax
            val dy = by - ay
            val len2 = dx * dx + dy * dy
            for (y in max(0, (min(ay, by) - r).toInt())..min(h - 1, (max(ay, by) + r).toInt())) {
                for (x in max(0, (min(ax, bx) - r).toInt())..min(w - 1, (max(ax, bx) + r).toInt())) {
                    val px = x + .5f
                    val py = y + .5f
                    val t = if (len2 == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0f, 1f)
                    val d = hypot(px - ax - t * dx, py - ay - t * dy)
                    if (d < r) {
                        val m = 1f - smoothstep(.55f * r, r, d)
                        val idx = y * w + x
                        if (m > cover.v[idx]) cover.v[idx] = m
                    }
                }
            }
        }
        for (i in out.v.indices) {
            val c = cover.v[i]
            if (c > 0f) out.v[i] = if (s.erase) out.v[i] * (1 - c) else max(out.v[i], c)
        }
    }
    return out
}
