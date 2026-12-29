package com.bismarkkoima.nubia.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Covers each stroke with a matching patch from nearby, shifted in colour to fit its surroundings. */
internal fun heal(img: Image, op: Heal): Image =
    op.strokes.filter { it.points.size >= 2 }.fold(img) { acc, s -> healStroke(acc, s) }

private fun healStroke(img: Image, stroke: Stroke): Image {
    val mask = strokeMask(listOf(stroke), img.w, img.h)
    val (ox, oy) = findPatch(img, stroke) ?: return img
    val dx = (ox * img.w).roundToInt()
    val dy = (oy * img.h).roundToInt()

    // Colour difference between here and the patch, known around the stroke and spread smoothly across it.
    val small = img.fittedTo(512)
    val sm = strokeMask(listOf(stroke), small.w, small.h, side = 512)
    val sdx = (ox * small.w).roundToInt()
    val sdy = (oy * small.h).roundToInt()
    val radius = max(2f, stroke.size * small.maxSide)
    val near = sm.map { if (it > 0f) 1f else 0f }.blurred(radius * .5f)
    val weight = Plane(small.w, small.h)
    val diff = Array(3) { Plane(small.w, small.h) }
    for (y in 0 until small.h) for (x in 0 until small.w) {
        val i = y * small.w + x
        val sx = x + sdx
        val sy = y + sdy
        if (sm.v[i] > 0f || near.v[i] < .02f || sx !in 0 until small.w || sy !in 0 until small.h) continue
        weight.v[i] = 1f
        val a = small.px[i]
        val b = small.px[sy * small.w + sx]
        for (c in 0..2) { val s = 16 - 8 * c; diff[c].v[i] = (((a shr s) and 255) - ((b shr s) and 255)) / 255f }
    }
    val ws = weight.blurred(radius)
    val ds = Array(3) { diff[it].blurred(radius) }
    return img.mapRgb { c, x, y ->
        val m = mask.at(x, y, img.w, img.h)
        if (m > 0f) {
            val p = img.px[(y + dy).coerceIn(0, img.h - 1) * img.w + (x + dx).coerceIn(0, img.w - 1)]
            val w = ws.at(x, y, img.w, img.h)
            for (i in 0..2) {
                val v = ((p shr (16 - 8 * i)) and 255) / 255f + if (w > 1e-3f) ds[i].at(x, y, img.w, img.h) / w else 0f
                c[i] = mix(c[i], v.coerceIn(0f, 1f), smoothstep(0f, .6f, m))
            }
        }
    }
}

/** Finds the shift, as fractions of the photo, whose surroundings look most like the stroke's own. */
private fun findPatch(img: Image, stroke: Stroke): Pair<Float, Float>? {
    // Always searched at the same small size, so preview and export pick the same patch.
    val s = img.fittedTo(384)
    val mask = strokeMask(listOf(stroke), s.w, s.h, side = 384)
    var x0 = s.w; var y0 = s.h; var x1 = -1; var y1 = -1
    for (y in 0 until s.h) for (x in 0 until s.w) if (mask.v[y * s.w + x] > 0f) {
        x0 = min(x0, x); x1 = max(x1, x); y0 = min(y0, y); y1 = max(y1, y)
    }
    if (x1 < 0) return null
    val r = max(2f, stroke.size * s.maxSide)
    val pad = max(2, (r * .5f).roundToInt())
    val ring = ArrayList<Int>()
    val inside = ArrayList<Int>()
    val step = max(1, max(x1 - x0, y1 - y0) / 60)
    for (y in max(0, y0 - pad)..min(s.h - 1, y1 + pad) step step) for (x in max(0, x0 - pad)..min(s.w - 1, x1 + pad) step step)
        (if (mask.v[y * s.w + x] > 0f) inside else ring).add(y * s.w + x)
    if (ring.isEmpty()) return null
    var best: Pair<Int, Int>? = null
    var bestCost = Double.MAX_VALUE
    for (scale in floatArrayOf(2.2f, 3f, 4.2f, 6f, 9f)) for (k in 0 until 24) {
        val a = 2 * PI * k / 24
        val dx = (cos(a) * r * scale).roundToInt()
        val dy = (sin(a) * r * scale).roundToInt()
        if (x0 + dx < 0 || y0 + dy < 0 || x1 + dx >= s.w || y1 + dy >= s.h) continue
        if (inside.any { mask.v[(it / s.w + dy) * s.w + it % s.w + dx] > 0f }) continue
        var cost = 0.0
        var n = 0
        for (i in ring) {
            val x = i % s.w + dx
            val y = i / s.w + dy
            if (x !in 0 until s.w || y !in 0 until s.h) continue
            val p = s.px[i]
            val q = s.px[y * s.w + x]
            val dr = ((p shr 16) and 255) - ((q shr 16) and 255)
            val dg = ((p shr 8) and 255) - ((q shr 8) and 255)
            val db = (p and 255) - (q and 255)
            cost += dr * dr + dg * dg + db * db
            n++
        }
        if (n < ring.size / 2 || n == 0) continue
        cost = cost / n * (1 + scale * .02)
        if (cost < bestCost) { bestCost = cost; best = dx to dy }
    }
    return best?.let { it.first.toFloat() / s.w to it.second.toFloat() / s.h }
}
