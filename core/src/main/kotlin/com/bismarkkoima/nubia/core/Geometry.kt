package com.bismarkkoima.nubia.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun crop(img: Image, op: Crop): Image {
    val x0 = (min(op.left, op.right).coerceIn(0f, 1f) * img.w).roundToInt().coerceAtMost(img.w - 1)
    val y0 = (min(op.top, op.bottom).coerceIn(0f, 1f) * img.h).roundToInt().coerceAtMost(img.h - 1)
    val x1 = (max(op.left, op.right).coerceIn(0f, 1f) * img.w).roundToInt().coerceAtLeast(x0 + 1)
    val y1 = (max(op.top, op.bottom).coerceIn(0f, 1f) * img.h).roundToInt().coerceAtLeast(y0 + 1)
    val out = Image(x1 - x0, y1 - y0)
    parallelRows(out.h) { y -> img.px.copyInto(out.px, y * out.w, (y + y0) * img.w + x0, (y + y0) * img.w + x1) }
    return out
}

/** The largest upright rectangle with the photo's own shape that fits inside the photo turned by [degrees]. */
fun straightenScale(w: Int, h: Int, degrees: Float): Float {
    val a = abs(degrees) * PI.toFloat() / 180f
    val c = cos(a)
    val s = sin(a)
    return min(w / (w * c + h * s), h / (w * s + h * c))
}

internal fun rotate(img: Image, op: Rotate): Image {
    val turns = ((op.quarterTurns % 4) + 4) % 4
    val swap = turns % 2 == 1
    val base = if (turns == 0 && !op.flipH && !op.flipV) img else Image(if (swap) img.h else img.w, if (swap) img.w else img.h).also { out ->
        parallelRows(out.h) { y ->
            for (x in 0 until out.w) {
                val fx = if (op.flipH) out.w - 1 - x else x
                val fy = if (op.flipV) out.h - 1 - y else y
                out.px[y * out.w + x] = when (turns) {
                    0 -> img.px[fy * img.w + fx]
                    1 -> img.px[(img.h - 1 - fx) * img.w + fy]
                    2 -> img.px[(img.h - 1 - fy) * img.w + (img.w - 1 - fx)]
                    else -> img.px[fx * img.w + (img.w - 1 - fy)]
                }
            }
        }
    }
    val deg = if (op.angle.isFinite()) op.angle.coerceIn(-45f, 45f) else 0f
    if (abs(deg) < .01f) return base
    val k = straightenScale(base.w, base.h, deg)
    val out = Image(max(1, (base.w * k).toInt()), max(1, (base.h * k).toInt()))
    val a = -deg * PI.toFloat() / 180f
    val c = cos(a)
    val s = sin(a)
    parallelRows(out.h) { y ->
        val dy = y + .5f - out.h / 2f
        for (x in 0 until out.w) {
            val dx = x + .5f - out.w / 2f
            out.px[y * out.w + x] = base.sample(dx * c - dy * s + base.w / 2f - .5f, dx * s + dy * c + base.h / 2f - .5f)
        }
    }
    return out
}

internal fun perspective(img: Image, op: Perspective): Image {
    val a = op.horizontal.unit() * .25f
    val b = op.vertical.unit() * .25f
    if (a == 0f && b == 0f) return img
    // This scale keeps every sample inside the photo, so no empty corners appear.
    val s = 1 - abs(a) - abs(b)
    val out = Image(img.w, img.h)
    parallelRows(out.h) { y ->
        val v = (y + .5f) * 2 / out.h - 1
        for (x in 0 until out.w) {
            val u = (x + .5f) * 2 / out.w - 1
            val d = s / (1 + a * u + b * v)
            out.px[y * out.w + x] = img.sample((u * d + 1) * img.w / 2 - .5f, (v * d + 1) * img.h / 2 - .5f)
        }
    }
    return out
}

private fun fill(w: Int, h: Int, color: Int) = Image(w, h).also { it.px.fill(color or 0xFF000000.toInt()) }

/** Copies [src] onto this image at (left, top), rounding its corners by [radius] pixels. */
internal fun Image.paste(src: Image, left: Int, top: Int, radius: Float = 0f) {
    parallelRows(src.h) { y ->
        val ty = y + top
        if (ty in 0 until h) for (x in 0 until src.w) {
            val tx = x + left
            if (tx !in 0 until w) continue
            val m = if (radius <= 0f) 1f else cornerCover(x + .5f, y + .5f, src.w.toFloat(), src.h.toFloat(), radius)
            if (m > 0f) px[ty * w + tx] = over(px[ty * w + tx], src.px[y * src.w + x], m)
        }
    }
}

internal fun cornerCover(x: Float, y: Float, w: Float, h: Float, r: Float): Float {
    val dx = max(max(r - x, x - (w - r)), 0f)
    val dy = max(max(r - y, y - (h - r)), 0f)
    if (dx == 0f || dy == 0f) return 1f
    return (r - kotlin.math.hypot(dx, dy) + .5f).coerceIn(0f, 1f)
}

/** Normal alpha compositing of [top], scaled by [opacity], over [bottom]. */
internal fun over(bottom: Int, top: Int, opacity: Float): Int {
    val ta = (top ushr 24) / 255f * opacity
    if (ta >= .999f) return top
    if (ta <= 0f) return bottom
    val ba = (bottom ushr 24) / 255f
    val a = ta + ba * (1 - ta)
    fun ch(s: Int) = to8((((top shr s) and 255) * ta + ((bottom shr s) and 255) * ba * (1 - ta)) / a / 255f)
    return argb(to8(a), ch(16), ch(8), ch(0))
}

internal fun frame(img: Image, op: Frame): Image {
    val b = max(1, (op.width.unit0() * .15f * img.maxSide).roundToInt())
    return when (op.style) {
        FrameStyle.SOLID -> fill(img.w + 2 * b, img.h + 2 * b, op.color).also { it.paste(img, b, b) }
        FrameStyle.ROUNDED -> fill(img.w + 2 * b, img.h + 2 * b, op.color)
            .also { it.paste(img, b, b, min(img.w, img.h) * .06f) }
        FrameStyle.INSTANT -> fill(img.w + 2 * b, img.h + 5 * b, op.color).also { it.paste(img, b, b) }
        FrameStyle.STAMP -> {
            val out = fill(img.w + 2 * b, img.h + 2 * b, op.color)
            out.paste(img, b, b)
            // Round holes along the edge, spaced to land on both corners.
            val r = max(1f, b * .28f)
            val nx = max(2, (out.w / (r * 3.2f)).roundToInt())
            val ny = max(2, (out.h / (r * 3.2f)).roundToInt())
            val sx = out.w.toFloat() / nx
            val sy = out.h.toFloat() / ny
            parallelRows(out.h) { y ->
                val py = y + .5f
                for (x in 0 until out.w) {
                    val px = x + .5f
                    if (min(min(px, out.w - px), min(py, out.h - py)) > r + 1) continue
                    val hx = (px / sx).roundToInt() * sx
                    val hy = (py / sy).roundToInt() * sy
                    val d = min(
                        kotlin.math.hypot(px - hx, min(py, out.h - py)), kotlin.math.hypot(py - hy, min(px, out.w - px)),
                    )
                    val i = y * out.w + x
                    out.px[i] = (((d - r + .5f).coerceIn(0f, 1f) * 255).toInt() shl 24) or (out.px[i] and 0xFFFFFF)
                }
            }
            out
        }
        FrameStyle.WINDOW -> window(img, max(6, b), op.color)
        FrameStyle.DOUBLE -> {
            val line = max(1, b / 8)
            val out = fill(img.w + 2 * b, img.h + 2 * b, op.color)
            val gap = b / 2
            val ink = if (luma(((op.color shr 16) and 255) / 255f, ((op.color shr 8) and 255) / 255f, (op.color and 255) / 255f) > .5f) 0x222222 else 0xEEEEEE
            out.paste(fill(out.w - 2 * gap, out.h - 2 * gap, ink), gap, gap)
            if (out.w > 2 * (gap + line) && out.h > 2 * (gap + line))
                out.paste(fill(out.w - 2 * (gap + line), out.h - 2 * (gap + line), op.color), gap + line, gap + line)
            out.paste(img, b, b)
            out
        }
    }
}

/** An old desktop window around the photo: raised edges, a title bar and three buttons. */
private fun window(img: Image, b: Int, color: Int): Image {
    val e = max(1, b / 10)
    val bar = b * 2
    val pad = max(3 * e, b / 3)
    val out = fill(img.w + 2 * pad, img.h + 2 * pad + bar + pad, FACE)
    out.raised(0, 0, out.w, out.h, e)
    // White is the frame tool's default colour, and a title bar needs contrast, so it becomes the usual blue.
    out.paste(fill(out.w - 2 * pad, bar, if (color == -1) 0x1F2F86 else color), pad, pad)
    val s = bar - 4 * e
    for (i in 0..2) {
        val x = out.w - pad - 2 * e - (3 - i) * s - (if (i < 2) 2 * e else 0)
        val y = pad + 2 * e
        if (x < pad) continue
        out.paste(fill(s, s, FACE), x, y)
        out.raised(x, y, s, s, e)
        val g = s / 4
        when (i) {
            0 -> out.paste(fill(max(1, s - 2 * g), max(1, 2 * e), 0x111111), x + g, y + s - g - 2 * e)
            1 -> {
                out.paste(fill(max(1, s - 2 * g), max(1, s - 2 * g), 0x111111), x + g, y + g)
                if (s - 2 * g > 4 * e) out.paste(fill(s - 2 * g - 2 * e, s - 2 * g - 3 * e, FACE), x + g + e, y + g + 2 * e)
            }
            else -> for (yy in g until s - g) for (xx in g until s - g)
                if (abs(xx - yy) <= e || abs(xx + yy - s + 1) <= e) out.px[(y + yy) * out.w + x + xx] = 0xFF111111.toInt()
        }
    }
    out.paste(img, pad, 2 * pad + bar)
    return out
}

private const val FACE = 0xC9C3B8

private fun Image.raised(x: Int, y: Int, w: Int, h: Int, e: Int) {
    if (w <= 2 * e || h <= 2 * e) return
    paste(fill(w, e, 0xF8F5EE), x, y)
    paste(fill(e, h, 0xF8F5EE), x, y)
    paste(fill(w, e, 0x55504A), x, y + h - e)
    paste(fill(e, h, 0x55504A), x + w - e, y)
}

internal fun fitCanvas(img: Image, op: FitCanvas): Image {
    val ratio = if (op.ratio.isFinite()) op.ratio.coerceIn(.2f, 5f) else 1f
    val pad = 1 + op.margin.unit0() * .5f
    var w = img.w * pad
    var h = img.h * pad
    if (w / h < ratio) w = h * ratio else h = w / ratio
    val cw = max(img.w, w.roundToInt())
    val ch = max(img.h, h.roundToInt())
    val out = when (op.fill) {
        CanvasFill.COLOR -> fill(cw, ch, op.color)
        CanvasFill.BLUR -> cover(img.fittedTo(512), cw, ch).let { bg ->
            val soft = bg.softRgb(.04f)
            bg.mapRgb { c, x, y -> for (i in 0..2) c[i] = soft[i].at(x, y, cw, ch) * .85f }
        }
    }
    out.paste(img, (cw - img.w) / 2, (ch - img.h) / 2)
    return out
}

/** Scales [img] to fill w x h, cutting off what does not fit. Zoom is at least 1, and pan runs -1..1. */
internal fun cover(img: Image, w: Int, h: Int, zoom: Float = 1f, panX: Float = 0f, panY: Float = 0f): Image {
    val k = max(w.toFloat() / img.w, h.toFloat() / img.h) * zoom.coerceIn(1f, 8f)
    // Shrink first with area averaging, because sampling alone would alias.
    val src = if (k < .75f) img.resized(max(1, (img.w * k).roundToInt()), max(1, (img.h * k).roundToInt())) else img
    val kx = max(w.toFloat() / src.w, h.toFloat() / src.h) * zoom.coerceIn(1f, 8f)
    val vw = w / kx
    val vh = h / kx
    val left = (src.w - vw) / 2 * (1 + panX.coerceIn(-1f, 1f))
    val top = (src.h - vh) / 2 * (1 + panY.coerceIn(-1f, 1f))
    val out = Image(w, h)
    parallelRows(h) { y ->
        for (x in 0 until w) out.px[y * w + x] = src.sample(left + (x + .5f) / kx - .5f, top + (y + .5f) / kx - .5f)
    }
    return out
}
