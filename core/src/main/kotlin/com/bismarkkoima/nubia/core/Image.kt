package com.bismarkkoima.nubia.core

import java.util.stream.IntStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** An image as non-premultiplied ARGB ints, the same layout Android's Bitmap.getPixels uses. */
class Image(val w: Int, val h: Int, val px: IntArray = IntArray(w * h)) {
    init {
        require(w > 0 && h > 0 && px.size == w * h) { "Bad image size ${w}x$h for ${px.size} pixels" }
    }

    val maxSide get() = max(w, h)

    fun hasTransparency(): Boolean = px.any { (it ushr 24) != 255 }

    /** Bilinear sample at pixel-centre coordinates, clamped at the edges. Colour is weighted by alpha. */
    fun sample(x: Float, y: Float): Int {
        val fx = x.coerceIn(0f, (w - 1).toFloat())
        val fy = y.coerceIn(0f, (h - 1).toFloat())
        val x0 = fx.toInt()
        val y0 = fy.toInt()
        val x1 = min(x0 + 1, w - 1)
        val y1 = min(y0 + 1, h - 1)
        val tx = fx - x0
        val ty = fy - y0
        val p00 = px[y0 * w + x0]
        val p10 = px[y0 * w + x1]
        val p01 = px[y1 * w + x0]
        val p11 = px[y1 * w + x1]
        val a00 = (p00 ushr 24) * (1 - tx) * (1 - ty)
        val a10 = (p10 ushr 24) * tx * (1 - ty)
        val a01 = (p01 ushr 24) * (1 - tx) * ty
        val a11 = (p11 ushr 24) * tx * ty
        val a = a00 + a10 + a01 + a11
        if (a < 0.5f) return 0
        fun ch(shift: Int): Int {
            val v = ((p00 shr shift) and 255) * a00 + ((p10 shr shift) and 255) * a10 +
                ((p01 shr shift) and 255) * a01 + ((p11 shr shift) and 255) * a11
            return (v / a + 0.5f).toInt().coerceIn(0, 255)
        }
        return ((a + 0.5f).toInt().coerceAtMost(255) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Resizes with area averaging when shrinking and bilinear filtering when growing. */
    fun resized(nw: Int, nh: Int): Image {
        if (nw == w && nh == h) return this
        val out = Image(max(1, nw), max(1, nh))
        val sx = w.toFloat() / out.w
        val sy = h.toFloat() / out.h
        if (sx <= 1f && sy <= 1f) {
            parallelRows(out.h) { y ->
                for (x in 0 until out.w) out.px[y * out.w + x] = sample((x + .5f) * sx - .5f, (y + .5f) * sy - .5f)
            }
            return out
        }
        // Exact area weights, so that a photo and its smaller copy give the same result.
        val kx = max(1f, sx)
        val ky = max(1f, sy)
        parallelRows(out.h) { y ->
            val top = ((y + .5f) * sy - ky / 2).coerceAtLeast(0f)
            val bottom = ((y + .5f) * sy + ky / 2).coerceAtMost(h.toFloat())
            for (x in 0 until out.w) {
                val left = ((x + .5f) * sx - kx / 2).coerceAtLeast(0f)
                val right = ((x + .5f) * sx + kx / 2).coerceAtMost(w.toFloat())
                var n = 0f; var a = 0f; var r = 0f; var g = 0f; var b = 0f
                var yy = top.toInt()
                while (yy < bottom && yy < h) {
                    val wy = min(bottom, yy + 1f) - max(top, yy.toFloat())
                    var xx = left.toInt()
                    while (xx < right && xx < w) {
                        val k = wy * (min(right, xx + 1f) - max(left, xx.toFloat()))
                        val p = px[yy * w + xx]
                        val pa = (p ushr 24) * k
                        n += k
                        a += pa
                        r += ((p shr 16) and 255) * pa
                        g += ((p shr 8) and 255) * pa
                        b += (p and 255) * pa
                        xx++
                    }
                    yy++
                }
                val alpha = if (n > 0f) (a / n + .5f).toInt().coerceAtMost(255) else 0
                out.px[y * out.w + x] = if (alpha == 0) 0 else
                    argb(alpha, (r / a + .5f).toInt().coerceAtMost(255), (g / a + .5f).toInt().coerceAtMost(255), (b / a + .5f).toInt().coerceAtMost(255))
            }
        }
        return out
    }

    fun fittedTo(side: Int): Image {
        if (maxSide <= side) return this
        val k = side.toFloat() / maxSide
        return resized(max(1, (w * k).roundToInt()), max(1, (h * k).roundToInt()))
    }
}

fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b

fun luma(r: Float, g: Float, b: Float) = .299f * r + .587f * g + .114f * b

fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

fun smoothstep(e0: Float, e1: Float, x: Float): Float {
    if (e0 == e1) return if (x < e0) 0f else 1f
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

private val workers = Runtime.getRuntime().availableProcessors().coerceIn(1, 8)

/** Runs [body] for each strip of rows across all cores. */
fun parallelStrips(h: Int, body: (Int, Int) -> Unit) {
    val n = min(h, workers * 4)
    if (n <= 1 || workers == 1) return body(0, h)
    IntStream.range(0, n).parallel().forEach { i -> body((h.toLong() * i / n).toInt(), (h.toLong() * (i + 1) / n).toInt()) }
}

inline fun parallelRows(h: Int, crossinline body: (Int) -> Unit) =
    parallelStrips(h) { a, b -> for (y in a until b) body(y) }

/** Applies [f] to every pixel's colour as 0..1 floats in a reusable array. Alpha is kept. */
inline fun Image.mapRgb(crossinline f: (c: FloatArray, x: Int, y: Int) -> Unit): Image {
    val src = px
    val width = w
    val out = Image(w, h)
    val dst = out.px
    parallelStrips(h) { y0, y1 ->
        val c = FloatArray(3)
        for (y in y0 until y1) for (x in 0 until width) {
            val i = y * width + x
            val p = src[i]
            c[0] = ((p shr 16) and 255) / 255f
            c[1] = ((p shr 8) and 255) / 255f
            c[2] = (p and 255) / 255f
            f(c, x, y)
            dst[i] = (p and 0xFF000000.toInt()) or (to8(c[0]) shl 16) or (to8(c[1]) shl 8) or to8(c[2])
        }
    }
    return out
}

fun to8(v: Float): Int = if (v <= 0f) 0 else if (v >= 1f) 255 else (v * 255f + .5f).toInt()
