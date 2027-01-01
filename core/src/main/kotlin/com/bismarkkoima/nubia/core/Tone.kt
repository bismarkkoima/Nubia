package com.bismarkkoima.nubia.core

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private fun gammaLut(brightness: Float): FloatArray {
    val g = 2f.pow(-brightness * 1.2f)
    return FloatArray(256) { (it / 255f).pow(g) }
}

/** Contrast that keeps black at black and white at white. */
internal fun contrast(c: Float, k: Float): Float {
    val x = c.coerceIn(0f, 1f)
    return if (k >= 0) mix(x, x * x * (3 - 2 * x), k * 1.2f) else mix(x, .5f, -k * .6f)
}

internal fun saturate(c: FloatArray, s: Float) {
    if (s == 0f) return
    val l = luma(c[0], c[1], c[2])
    val k = if (s > 0) 1 + s * 1.2f else 1 + s
    for (i in 0..2) c[i] = l + (c[i] - l) * k
}

/** Shifts colour temperature and tint while holding brightness. */
internal fun warm(c: FloatArray, warmth: Float, tint: Float = 0f) {
    if (warmth == 0f && tint == 0f) return
    val before = luma(c[0], c[1], c[2])
    c[0] *= 1 + .28f * warmth + .1f * tint
    c[1] *= 1 - .18f * tint
    c[2] *= 1 - .32f * warmth + .1f * tint
    val after = luma(c[0], c[1], c[2])
    if (after > 1e-4f) for (i in 0..2) c[i] *= before / after
}

internal fun scaleTo(c: FloatArray, from: Float, to: Float) {
    // Ratio scaling keeps hue. Near black the ratio is unstable, so add the difference instead.
    val target = to.coerceIn(0f, 1f)
    val t = smoothstep(.02f, .12f, from)
    val ratio = if (from > 1e-3f) min(target / from, 4f) else 1f
    val add = target - from
    for (i in 0..2) c[i] = mix(c[i] + add, c[i] * ratio, t)
}

internal fun tune(img: Image, op: Tune): Image {
    val lut = gammaLut(op.brightness.unit())
    val k = op.contrast.unit()
    val sat = op.saturation.unit()
    val amb = op.ambiance.unit()
    val hi = op.highlights.unit()
    val sh = op.shadows.unit()
    val w = op.warmth.unit()
    val soft = if (amb != 0f || hi != 0f || sh != 0f) img.softLuma(.02f) else null
    return img.mapRgb { c, x, y ->
        if (soft != null) {
            val s = soft.at(x, y, img.w, img.h)
            val l = luma(c[0], c[1], c[2])
            val dark = (1 - s) * (1 - s)
            var target = l
            target += sh * dark * (if (sh > 0) .9f * l.pow(.6f) * (1 - l) else .8f * l)
            target += hi * s * s * (if (hi > 0) .5f * (1 - l) else .45f * l)
            target += amb * .35f * ((.5f - s) * .6f + (l - s)) * (4 * l * (1 - l)).coerceIn(0f, 1f)
            scaleTo(c, l, target)
        }
        for (i in 0..2) c[i] = contrast(lut[to8(c[i])], k)
        saturate(c, sat + amb * .25f)
        warm(c, w)
    }
}

internal fun whiteBalance(img: Image, op: WhiteBalance): Image {
    val t = op.temperature.unit()
    val g = op.tint.unit()
    return img.mapRgb { c, _, _ -> warm(c, t, g) }
}

internal fun details(img: Image, op: Details): Image {
    val st = op.structure.unit()
    val sharp = op.sharpening.unit0()
    val soft = if (st != 0f) img.softLuma(.012f, 1024) else null
    val fine = if (sharp > 0f) img.lumaPlane().blurred(max(1f, img.maxSide * .0012f)) else null
    return img.mapRgb { c, x, y ->
        val l = luma(c[0], c[1], c[2])
        var add = 0f
        if (soft != null) add += (l - soft.at(x, y, img.w, img.h)) * st * (if (st > 0) 1.3f else .8f)
        if (fine != null) add += (l - fine.v[y * img.w + x]) * sharp * 2f
        scaleTo(c, l, l + add.coerceIn(-.35f, .35f))
    }
}

internal fun hdr(img: Image, op: Hdr): Image {
    val s = op.strength.unit0()
    val b = gammaLut(op.brightness.unit() * .6f)
    val sat = op.saturation.unit()
    val wide = img.softLuma(.03f)
    val near = img.softLuma(.008f, 1024)
    return img.mapRgb { c, x, y ->
        val l = luma(c[0], c[1], c[2])
        val base = wide.at(x, y, img.w, img.h)
        val detail = (l - base) * .6f + (l - near.at(x, y, img.w, img.h)) * .8f
        scaleTo(c, l, l + s * ((.5f - base) * .4f * (4 * l * (1 - l)).coerceIn(0f, 1f) + detail))
        for (i in 0..2) c[i] = b[to8(c[i])]
        saturate(c, sat)
    }
}

internal fun tonalContrast(img: Image, op: TonalContrast): Image {
    val hi = op.high.unit0()
    val mid = op.mid.unit0()
    val lo = op.low.unit0()
    val soft = img.softLuma(.015f, 1024)
    return img.mapRgb { c, x, y ->
        val l = luma(c[0], c[1], c[2])
        val s = soft.at(x, y, img.w, img.h)
        val wl = 1 - smoothstep(.15f, .5f, s)
        val wh = smoothstep(.5f, .85f, s)
        val k = lo * wl + hi * wh + mid * (1 - wl - wh).coerceAtLeast(0f)
        scaleTo(c, l, l + (l - s) * k * 1.8f)
    }
}

internal fun glow(img: Image, op: Glow): Image {
    val a = op.amount.unit0()
    val sat = op.saturation.unit()
    val w = op.warmth.unit()
    val soft = img.softRgb(.02f)
    return img.mapRgb { c, x, y ->
        for (i in 0..2) {
            val s = soft[i].at(x, y, img.w, img.h)
            // Softens the picture and lifts the bright areas.
            c[i] = mix(c[i], 1 - (1 - c[i]) * (1 - s * s * .8f), a)
            c[i] = mix(c[i], s, a * .25f)
        }
        saturate(c, sat)
        warm(c, w)
    }
}

/** Smooth, monotone curve through the points (Fritsch-Carlson), as a 256-entry table. */
fun curveLut(points: List<CurvePoint>): FloatArray {
    val p = points.filter { it.x.isFinite() && it.y.isFinite() }.take(32)
        .map { CurvePoint(it.x.coerceIn(0f, 1f), it.y.coerceIn(0f, 1f)) }.sortedBy { it.x }
        .fold(mutableListOf<CurvePoint>()) { acc, q -> if (acc.isEmpty() || q.x - acc.last().x > 1e-3f) acc.add(q); acc }
    if (p.size < 2) return FloatArray(256) { it / 255f }
    val n = p.size
    val d = FloatArray(n - 1) { (p[it + 1].y - p[it].y) / (p[it + 1].x - p[it].x) }
    val m = FloatArray(n) {
        when {
            it == 0 -> d[0]
            it == n - 1 -> d[n - 2]
            d[it - 1] * d[it] <= 0 -> 0f
            else -> (d[it - 1] + d[it]) / 2
        }
    }
    for (i in 0 until n - 1) {
        if (d[i] == 0f) { m[i] = 0f; m[i + 1] = 0f; continue }
        val a = m[i] / d[i]
        val b = m[i + 1] / d[i]
        val s = a * a + b * b
        if (s > 9) { val t = 3 / kotlin.math.sqrt(s); m[i] = t * a * d[i]; m[i + 1] = t * b * d[i] }
    }
    var seg = 0
    return FloatArray(256) {
        val x = it / 255f
        if (x <= p[0].x) return@FloatArray p[0].y
        if (x >= p[n - 1].x) return@FloatArray p[n - 1].y
        while (x > p[seg + 1].x) seg++
        val h = p[seg + 1].x - p[seg].x
        val t = (x - p[seg].x) / h
        val t2 = t * t
        val t3 = t2 * t
        ((2 * t3 - 3 * t2 + 1) * p[seg].y + (t3 - 2 * t2 + t) * h * m[seg] +
            (3 * t2 - 2 * t3) * p[seg + 1].y + (t3 - t2) * h * m[seg + 1]).coerceIn(0f, 1f)
    }
}

internal fun curves(img: Image, op: Curves): Image {
    val all = curveLut(op.rgb)
    val ch = arrayOf(curveLut(op.red), curveLut(op.green), curveLut(op.blue))
    val mask = if (op.strokes.isEmpty()) null else
        strokeMask(op.strokes, img.w, img.h, if (op.strokes[0].erase) Plane(1, 1, floatArrayOf(1f)) else null)
    return img.mapRgb { c, x, y ->
        val m = mask?.at(x, y, img.w, img.h) ?: 1f
        for (i in 0..2) c[i] = mix(c[i], all[to8(ch[i][to8(c[i])])], m)
    }
}

/** Each point affects its circle, most where the colour is close to the colour under the point. */
internal fun selective(img: Image, op: Selective): Image {
    class P(val x: Float, val y: Float, val r: Float, val c: FloatArray, val b: Float, val k: Float, val s: Float)
    val small = img.fittedTo(256)
    val pts = op.points.take(16).map {
        val p = small.sample(it.x.coerceIn(0f, 1f) * small.w - .5f, it.y.coerceIn(0f, 1f) * small.h - .5f)
        P(
            it.x * img.w, it.y * img.h, max(1f, it.radius.unit0() * img.maxSide),
            floatArrayOf(((p shr 16) and 255) / 255f, ((p shr 8) and 255) / 255f, (p and 255) / 255f),
            it.brightness.unit(), it.contrast.unit(), it.saturation.unit(),
        )
    }
    if (pts.isEmpty()) return img
    return img.mapRgb { c, x, y ->
        for (p in pts) {
            val dx = x + .5f - p.x
            val dy = y + .5f - p.y
            val d2 = (dx * dx + dy * dy) / (p.r * p.r)
            if (d2 >= 1f) continue
            val e0 = c[0] - p.c[0]
            val e1 = c[1] - p.c[1]
            val e2 = c[2] - p.c[2]
            val m = (1 - d2) * (1 - d2) * exp(-(e0 * e0 + e1 * e1 + e2 * e2) / .18f)
            if (m < .004f) continue
            val g = 2f.pow(-p.b * 1.2f * m)
            for (i in 0..2) c[i] = contrast(c[i].coerceIn(0f, 1f).pow(g), p.k * m)
            saturate(c, p.s * m)
        }
    }
}

internal fun brush(img: Image, op: Brush): Image {
    if (op.strokes.isEmpty()) return img
    val mask = strokeMask(op.strokes, img.w, img.h)
    val a = op.amount.unit()
    return img.mapRgb { c, x, y ->
        val m = mask.at(x, y, img.w, img.h) * a
        if (m != 0f) when (op.effect) {
            BrushEffect.EXPOSURE -> { val k = 2f.pow(m * 1.5f); for (i in 0..2) c[i] *= k }
            BrushEffect.DODGE_BURN -> { val g = 2f.pow(-m); for (i in 0..2) c[i] = c[i].pow(g) }
            BrushEffect.TEMPERATURE -> warm(c, m)
            BrushEffect.SATURATION -> saturate(c, m)
        }
    }
}

/** Stretches the tonal range and lifts dull colour. */
fun autoTune(img: Image): Tune {
    val s = img.fittedTo(256)
    val l = s.lumaPlane().v.copyOf().also { it.sort() }
    val lo = l[(l.size * .02f).toInt()]
    val hi = l[((l.size - 1) * .98f).toInt()]
    val mid = l[l.size / 2]
    val spread = hi - lo
    return Tune(
        brightness = ((.47f - mid) * 90).coerceIn(-30f, 35f).round(),
        contrast = ((.85f - spread) * 80).coerceIn(0f, 40f).round(),
        shadows = ((.25f - l[l.size / 5]) * 80).coerceIn(0f, 25f).round(),
        highlights = (-(hi - .93f) * 250).coerceIn(-20f, 0f).round(),
        saturation = 8f, ambiance = 10f,
    )
}

/** Grey-world estimate: finds the shift that makes the average colour neutral. */
fun autoWhiteBalance(img: Image): WhiteBalance {
    val s = img.fittedTo(128)
    var r = 0.0; var g = 0.0; var b = 0.0
    for (p in s.px) { r += (p shr 16) and 255; g += (p shr 8) and 255; b += p and 255 }
    if (r < 1 || g < 1 || b < 1) return WhiteBalance()
    val mean = floatArrayOf((r / s.px.size / 255).toFloat(), (g / s.px.size / 255).toFloat(), (b / s.px.size / 255).toFloat())
    var best = WhiteBalance()
    var bestErr = Float.MAX_VALUE
    // Stops at 60, so that a sunset is not turned grey.
    for (t in -60..60 step 4) for (i in -60..60 step 4) {
        val c = mean.copyOf()
        warm(c, t / 100f, i / 100f)
        val e = max(c[0], max(c[1], c[2])) - min(c[0], min(c[1], c[2])) + (t * t + i * i) * 1e-7f
        if (e < bestErr) { bestErr = e; best = WhiteBalance(t.toFloat(), i.toFloat()) }
    }
    return best
}

private fun Float.round() = kotlin.math.round(this)
