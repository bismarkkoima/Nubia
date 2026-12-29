package com.bismarkkoima.nubia.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// Colours are compared in OKLab, where equal distances look equally different and a hue stays the same hue
// from shadow to highlight. That is what lets one hue be picked out cleanly.

private val toLinear = FloatArray(256) { val c = it / 255f; if (c <= .04045f) c / 12.92f else ((c + .055f) / 1.055f).pow(2.4f) }

private val fromLinear = FloatArray(4097) { val c = it / 4096f; if (c <= .0031308f) c * 12.92f else 1.055f * c.pow(1 / 2.4f) - .055f }

private fun encode(c: Float): Float {
    val p = c.coerceIn(0f, 1f) * 4096
    val i = min(p.toInt(), 4095)
    return mix(fromLinear[i], fromLinear[i + 1], p - i)
}

/** Writes L, a and b of a packed colour into [out]. */
internal fun oklab(p: Int, out: FloatArray) {
    val r = toLinear[(p shr 16) and 255]
    val g = toLinear[(p shr 8) and 255]
    val b = toLinear[p and 255]
    val l = cbrt(.41222147f * r + .53633254f * g + .051445995f * b)
    val m = cbrt(.2119035f * r + .6806995f * g + .10739696f * b)
    val s = cbrt(.08830246f * r + .28171884f * g + .6299787f * b)
    out[0] = .21045426f * l + .7936178f * m - .004072047f * s
    out[1] = 1.9779985f * l - 2.4285922f * m + .4505937f * s
    out[2] = .025904037f * l + .78277177f * m - .80867577f * s
}

/** Turns OKLab back into 0..1 RGB. Colours a screen cannot show lose strength instead of changing hue. */
internal fun fromOklab(lab: FloatArray, c: FloatArray) {
    var k = 1f
    repeat(6) { i ->
        val a = lab[1] * k
        val b = lab[2] * k
        val l = (lab[0] + .39633778f * a + .21580376f * b).let { it * it * it }
        val m = (lab[0] - .105561346f * a - .06385417f * b).let { it * it * it }
        val s = (lab[0] - .08948418f * a - 1.2914855f * b).let { it * it * it }
        c[0] = 4.0767417f * l - 3.3077116f * m + .23096994f * s
        c[1] = -1.268438f * l + 2.6097574f * m - .34131938f * s
        c[2] = -.0041960863f * l - .7034186f * m + 1.7076147f * s
        val over = max(c[0], max(c[1], c[2]))
        val under = min(c[0], min(c[1], c[2]))
        if (i == 5 || (over <= 1.002f && under >= -.002f)) {
            for (j in 0..2) c[j] = encode(c[j])
            return
        }
        k *= .85f
    }
}

private const val DEG = 180f / PI.toFloat()

internal fun hueOf(a: Float, b: Float): Float { val h = atan2(b, a) * DEG; return if (h < 0) h + 360 else h }

internal fun hueGap(a: Float, b: Float): Float { val d = abs(a - b) % 360; return if (d > 180) 360 - d else d }

/** The named colours: the centre of each hue and how far to each side people still call it that colour. */
enum class NamedColor(val label: String, val hue: Float, val spread: Float, val swatch: Int) {
    RED("Red", 25f, 19f, 0xFFE0342B.toInt()), ORANGE("Orange", 58f, 15f, 0xFFF08A24.toInt()),
    YELLOW("Yellow", 101f, 20f, 0xFFF5D327.toInt()), GREEN("Green", 141f, 27f, 0xFF3FA845.toInt()),
    TEAL("Teal", 193f, 22f, 0xFF1FB5AC.toInt()), BLUE("Blue", 254f, 32f, 0xFF2F6FE0.toInt()),
    PURPLE("Purple", 305f, 20f, 0xFF8A4FD0.toInt()), PINK("Pink", 350f, 20f, 0xFFEE6AA7.toInt())
}

fun NamedColor.pick() = PickedColor(hue, spread, swatch)

/** Reads the colour around a tapped spot. Null when it is too grey to have a hue. */
fun pickColor(img: Image, x: Float, y: Float): PickedColor? {
    val s = img.fittedTo(512)
    val cx = (x.coerceIn(0f, 1f) * (s.w - 1)).toInt()
    val cy = (y.coerceIn(0f, 1f) * (s.h - 1)).toInt()
    val lab = FloatArray(3)
    var a = 0f; var b = 0f; var r = 0; var g = 0; var bl = 0; var n = 0
    for (yy in max(0, cy - 2)..min(s.h - 1, cy + 2)) for (xx in max(0, cx - 2)..min(s.w - 1, cx + 2)) {
        val p = s.px[yy * s.w + xx]
        oklab(p, lab)
        a += lab[1]; b += lab[2]
        r += (p shr 16) and 255; g += (p shr 8) and 255; bl += p and 255
        n++
    }
    if (hypot(a / n, b / n) < .025f) return null
    return PickedColor(hueOf(a, b), 18f, argb(255, r / n, g / n, bl / n))
}

/**
 * How much each pixel belongs to the picked colours. It is worked out on a small copy, cleaned of speckles without
 * crossing colour edges, and then fitted to the full photo's own edges (joint bilateral upsampling).
 */
internal class ColorMask(img: Image, private val op: ColorPop) {
    private val iw = img.w
    private val ih = img.h
    private val small = img.fittedTo(768)
    private val sw = small.w
    private val sh = small.h
    private val lab = FloatArray(sw * sh * 3)
    private val m: FloatArray
    private val width = .4f + op.range.unit0() * 1.2f
    private val soft = 3f + op.softness.unit0() * 22f
    private val keep = if (op.strokes.isEmpty()) null else strokeMask(op.strokes, iw, ih)
    private val drop = if (op.strokes.isEmpty()) null else strokeMask(op.strokes.map { it.copy(erase = !it.erase) }, iw, ih)

    init {
        parallelStrips(sh) { y0, y1 ->
            val t = FloatArray(3)
            for (i in y0 * sw until y1 * sw) { oklab(small.px[i], t); t.copyInto(lab, i * 3) }
        }
        repeat(2) { cleanColors() }
        var cur = FloatArray(sw * sh)
        parallelRows(sh) { y -> for (i in y * sw until (y + 1) * sw) cur[i] = belongs(lab[i * 3], lab[i * 3 + 1], lab[i * 3 + 2]) }
        run {
            val src = cur
            val next = FloatArray(sw * sh)
            parallelRows(sh) { y ->
                for (x in 0 until sw) {
                    val i = y * sw + x
                    var sum = 0f
                    var ws = 0f
                    for (yy in max(0, y - 2)..min(sh - 1, y + 2)) for (xx in max(0, x - 2)..min(sw - 1, x + 2)) {
                        val j = yy * sw + xx
                        val w = close(i * 3, j * 3)
                        sum += w * src[j]
                        ws += w
                    }
                    next[i] = sum / ws
                }
            }
            cur = next
        }
        m = cur
    }

    /** Averages hue and strength with similar neighbours, so camera noise does not look like colour. */
    private fun cleanColors() {
        val src = lab.copyOf()
        parallelRows(sh) { y ->
            for (x in 0 until sw) {
                val i = (y * sw + x) * 3
                var a = 0f
                var b = 0f
                var ws = 0f
                for (yy in max(0, y - 2)..min(sh - 1, y + 2)) for (xx in max(0, x - 2)..min(sw - 1, x + 2)) {
                    val j = (yy * sw + xx) * 3
                    val dl = src[i] - src[j]
                    val da = src[i + 1] - src[j + 1]
                    val db = src[i + 2] - src[j + 2]
                    val w = falloff(dl * dl * 12 + (da * da + db * db) * 120)
                    a += w * src[j + 1]
                    b += w * src[j + 2]
                    ws += w
                }
                lab[i + 1] = a / ws
                lab[i + 2] = b / ws
            }
        }
    }

    /** Close to exp(-d), and much cheaper. */
    private fun falloff(d: Float): Float { val q = 1 / (1 + d * .25f); val r = q * q; return r * r }

    private fun close(i: Int, j: Int): Float {
        val dl = lab[i] - lab[j]
        val da = lab[i + 1] - lab[j + 1]
        val db = lab[i + 2] - lab[j + 2]
        return falloff(dl * dl * 15 + (da * da + db * db) * 500)
    }

    private fun belongs(l: Float, a: Float, b: Float): Float {
        val c = hypot(a, b)
        // Greys and near-blacks have no reliable hue.
        val sure = smoothstep(.022f, .05f, c) * smoothstep(.1f, .2f, l)
        if (sure == 0f) return 0f
        val h = hueOf(a, b)
        var best = 0f
        for (t in op.colors) {
            val half = t.spread.coerceIn(2f, 60f) * width
            best = max(best, 1 - smoothstep(half, half + soft, hueGap(h, t.hue)))
        }
        return best * sure
    }

    /** [t] holds the OKLab colour of the pixel. */
    fun at(t: FloatArray, x: Int, y: Int): Float {
        val fx = ((x + .5f) * sw / iw - .5f).coerceIn(0f, sw - 1f)
        val fy = ((y + .5f) * sh / ih - .5f).coerceIn(0f, sh - 1f)
        val x0 = fx.toInt()
        val y0 = fy.toInt()
        // A pixel unlike all its neighbours in the small copy is fine detail, so its own colour decides.
        var sum = 0f
        var ws = 0f
        for (dy in 0..1) for (dx in 0..1) {
            val i = min(y0 + dy, sh - 1) * sw + min(x0 + dx, sw - 1)
            val dl = t[0] - lab[i * 3]
            val da = t[1] - lab[i * 3 + 1]
            val db = t[2] - lab[i * 3 + 2]
            val w = (if (dx == 0) 1 - (fx - x0) else fx - x0) * (if (dy == 0) 1 - (fy - y0) else fy - y0) *
                falloff(dl * dl * 15 + (da * da + db * db) * 150)
            sum += w * m[i]
            ws += w
        }
        var v = if (ws > .05f) sum / ws else mix(belongs(t[0], t[1], t[2]), sum / (ws + 1e-6f), ws / .05f)
        if (op.invert) v = 1 - v
        if (drop != null) v *= 1 - drop.at(x, y, iw, ih)
        if (keep != null) v = max(v, keep.at(x, y, iw, ih))
        return v
    }
}

/** Runs [f] on every pixel with its colour in OKLab. When [f] returns true the new OKLab colour is written back. */
internal inline fun Image.mapLab(crossinline f: (lab: FloatArray, x: Int, y: Int) -> Boolean): Image {
    val out = Image(w, h, px.copyOf())
    parallelStrips(h) { y0, y1 ->
        val lab = FloatArray(3)
        val c = FloatArray(3)
        for (y in y0 until y1) for (x in 0 until w) {
            val i = y * w + x
            oklab(px[i], lab)
            if (f(lab, x, y)) {
                fromOklab(lab, c)
                out.px[i] = (px[i] and 0xFF000000.toInt()) or (to8(c[0]) shl 16) or (to8(c[1]) shl 8) or to8(c[2])
            }
        }
    }
    return out
}

internal fun colorPop(img: Image, op: ColorPop): Image {
    if (op.colors.isEmpty() && op.strokes.isEmpty()) return img
    val mask = ColorMask(img, op)
    val fade = op.fade.unit0()
    val dim = op.dim.unit()
    val boost = op.boost.unit()
    val turn = op.shift.unit() * PI.toFloat()
    val light = op.light.unit()
    return img.mapLab { t, x, y ->
        val m = mask.at(t, x, y)
        if (op.showMask) { t[0] = m; t[1] = 0f; t[2] = 0f; return@mapLab true }
        // Inside: new hue, strength and lightness.
        val c = cos(turn * m)
        val s = sin(turn * m)
        val k = (1 + boost * m * (if (boost > 0) .8f else 1f)) * mix(1 - fade, 1f, m)
        val a = (t[1] * c - t[2] * s) * k
        val b = (t[1] * s + t[2] * c) * k
        t[0] = (t[0] * (1 + light * .3f * m) * (1 + dim * .45f * (1 - m))).coerceIn(0f, 1f)
        t[1] = a
        t[2] = b
        true
    }
}

internal fun colorMix(img: Image, op: ColorMix): Image {
    val bands = NamedColor.entries.mapIndexed { i, n -> n to op.bands.getOrElse(i) { Band() } }
    if (bands.all { it.second == Band() }) return img
    // Weights for each whole degree of hue. They add up to 1, so neighbouring colours blend without steps.
    val hueT = FloatArray(361)
    val satT = FloatArray(361)
    val lumT = FloatArray(361)
    for (d in 0..360) {
        var ws = 0f
        for ((n, b) in bands) {
            val g = hueGap(d.toFloat(), n.hue) / (n.spread * .9f)
            val w = exp(-g * g)
            ws += w
            hueT[d] += w * b.hue.unit() * 35 / DEG
            satT[d] += w * b.saturation.unit()
            lumT[d] += w * b.lightness.unit()
        }
        hueT[d] /= ws; satT[d] /= ws; lumT[d] /= ws
    }
    return img.mapLab { t, _, _ ->
        val c = hypot(t[1], t[2])
        val sure = smoothstep(.01f, .05f, c)
        if (sure == 0f) return@mapLab false
        val h = hueOf(t[1], t[2]).coerceIn(0f, 359.99f)
        val i = h.toInt()
        val f = h - i
        val turn = mix(hueT[i], hueT[i + 1], f) * sure
        val sat = mix(satT[i], satT[i + 1], f)
        val k = 1 + sat * sure * (if (sat > 0) .9f else 1f)
        val co = cos(turn) * k
        val si = sin(turn) * k
        val a = t[1] * co - t[2] * si
        t[2] = t[1] * si + t[2] * co
        t[1] = a
        t[0] = (t[0] * (1 + mix(lumT[i], lumT[i + 1], f) * sure * .35f)).coerceIn(0f, 1f)
        true
    }
}

internal fun colorGrade(img: Image, op: ColorGrade): Image {
    fun tint(hue: Float, amount: Float): FloatArray {
        val h = (if (hue.isFinite()) hue.coerceIn(0f, 360f) else 0f) / DEG
        val k = amount.unit0() * .11f
        return floatArrayOf(cos(h) * k, sin(h) * k)
    }
    val lo = tint(op.shadowHue, op.shadowAmount)
    val mi = tint(op.midHue, op.midAmount)
    val hi = tint(op.highHue, op.highAmount)
    val shift = op.balance.unit() * .2f
    return img.mapLab { t, _, _ ->
        val l = t[0] + shift
        val wl = 1 - smoothstep(.15f, .6f, l)
        val wh = smoothstep(.5f, .9f, l)
        val wm = (1 - wl - wh).coerceAtLeast(0f)
        // Pure black and pure white stay clean.
        val edge = smoothstep(0f, .12f, t[0]) * (1 - smoothstep(.94f, 1f, t[0]) * .7f)
        t[1] += (lo[0] * wl + mi[0] * wm + hi[0] * wh) * edge
        t[2] += (lo[1] * wl + mi[1] * wm + hi[1] * wh) * edge
        true
    }
}

/** Removes haze using the dark-channel idea: clear outdoor areas nearly always have one dark colour channel. */
internal fun dehaze(img: Image, op: Dehaze): Image {
    val k = op.amount.unit()
    if (k == 0f) return img
    val s = img.fittedTo(256)
    val dark = Plane(s.w, s.h, FloatArray(s.px.size) { val p = s.px[it]; min((p shr 16) and 255, min((p shr 8) and 255, p and 255)) / 255f })
    val low = Plane(s.w, s.h)
    parallelRows(s.h) { y ->
        for (x in 0 until s.w) {
            var v = 1f
            for (yy in max(0, y - 3)..min(s.h - 1, y + 3)) for (xx in max(0, x - 3)..min(s.w - 1, x + 3)) v = min(v, dark.v[yy * s.w + xx])
            low.v[y * s.w + x] = v
        }
    }
    val haze = low.blurred(8f)
    // The haze's colour is the average of the haziest hundredth of the photo.
    val order = low.v.indices.sortedByDescending { low.v[it] }.take(max(1, low.v.size / 100))
    val air = FloatArray(3) { c -> (order.sumOf { (s.px[it] shr (16 - 8 * c)) and 255 } / order.size / 255f).coerceIn(.35f, 1f) }
    return img.mapRgb { c, x, y ->
        val h = haze.at(x, y, img.w, img.h)
        if (k > 0) {
            val t = (1 - .9f * k * h / air.max()).coerceIn(.25f, 1f)
            for (i in 0..2) c[i] = (c[i] - air[i]) / t + air[i]
            saturate(c, .12f * k)
        } else for (i in 0..2) c[i] = mix(c[i], air[i], -k * .55f * (.4f + .6f * h))
    }
}

/** Evens out skin texture while edges such as eyes and hair stay sharp. The range covers light to very dark skin. */
internal fun portrait(img: Image, op: Portrait): Image {
    val smooth = op.smooth.unit0()
    val light = op.light.unit0()
    val warmth = op.warmth.unit()
    val s = img.fittedTo(1024)
    val l = s.lumaPlane()
    val r = max(2f, s.maxSide * .007f)
    val mean = l.blurred(r)
    val sq = l.map { it * it }.blurred(r)
    val pa = Plane(s.w, s.h, FloatArray(l.v.size) { val v = max(0f, sq.v[it] - mean.v[it] * mean.v[it]); v / (v + .0025f) })
    val pb = Plane(s.w, s.h, FloatArray(l.v.size) { mean.v[it] * (1 - pa.v[it]) }).blurred(r)
    val pas = pa.blurred(r)
    val skin = Plane(s.w, s.h).also { p ->
        val t = FloatArray(3)
        for (i in p.v.indices) {
            oklab(s.px[i], t)
            val c = hypot(t[1], t[2])
            p.v[i] = (1 - smoothstep(24f, 40f, hueGap(hueOf(t[1], t[2]), 53f))) * smoothstep(.015f, .035f, c) *
                (1 - smoothstep(.15f, .2f, c)) * smoothstep(.18f, .28f, t[0])
        }
    }.blurred(3f)
    return img.mapRgb { c, x, y ->
        val m = skin.at(x, y, img.w, img.h)
        if (m > .01f) {
            val v = luma(c[0], c[1], c[2])
            val soft = pas.at(x, y, img.w, img.h) * v + pb.at(x, y, img.w, img.h)
            var to = mix(v, soft, smooth * m * .85f)
            to += light * m * .5f * to * (1 - to)
            scaleTo(c, v, to)
            warm(c, warmth * m * .6f)
        }
    }
}

/** A colour lookup table read from a .cube file. Red changes fastest. */
class Lut3D(val size: Int, private val v: FloatArray) {
    internal fun apply(c: FloatArray, strength: Float) {
        val n = size - 1
        val r = c[0].coerceIn(0f, 1f) * n
        val g = c[1].coerceIn(0f, 1f) * n
        val b = c[2].coerceIn(0f, 1f) * n
        val r0 = min(r.toInt(), n - 1); val g0 = min(g.toInt(), n - 1); val b0 = min(b.toInt(), n - 1)
        val fr = r - r0; val fg = g - g0; val fb = b - b0
        val at = ((b0 * size + g0) * size + r0) * 3
        val dg = size * 3
        val db = size * size * 3
        for (i in 0..2) {
            val p = at + i
            val x0 = mix(mix(v[p], v[p + 3], fr), mix(v[p + dg], v[p + dg + 3], fr), fg)
            val x1 = mix(mix(v[p + db], v[p + db + 3], fr), mix(v[p + db + dg], v[p + db + dg + 3], fr), fg)
            c[i] = mix(c[i], mix(x0, x1, fb), strength)
        }
    }

    companion object {
        const val MAX_FILE = 12 * 1024 * 1024

        /** Null when the text is not a 3D .cube table that Nubia can use. */
        fun parse(text: String): Lut3D? {
            var size = 0
            var out = FloatArray(0)
            var n = 0
            for (raw in text.lineSequence()) {
                val line = raw.trim()
                if (line.isEmpty() || line[0] == '#') continue
                val f = line.split(' ', '\t').filter { it.isNotEmpty() }
                when {
                    f[0] == "LUT_3D_SIZE" -> {
                        if (size != 0) return null
                        size = f.getOrNull(1)?.toIntOrNull()?.takeIf { it in 2..65 } ?: return null
                        out = FloatArray(size * size * size * 3)
                    }
                    f[0] == "LUT_1D_SIZE" -> return null
                    f[0] == "DOMAIN_MIN" -> if (f.drop(1).any { it.toFloatOrNull() != 0f }) return null
                    f[0] == "DOMAIN_MAX" -> if (f.drop(1).any { it.toFloatOrNull() != 1f }) return null
                    f[0][0].isLetter() -> {}
                    else -> {
                        if (f.size < 3 || n + 3 > out.size) return null
                        for (i in 0..2) out[n++] = f[i].toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: return null
                    }
                }
            }
            return if (size > 0 && n == out.size) Lut3D(size, out) else null
        }
    }
}

internal fun lut(img: Image, op: Lut, assets: Assets): Image {
    val t = assets.lut(op.id) ?: return img
    val s = op.strength.unit0()
    return img.mapRgb { c, _, _ -> t.apply(c, s) }
}

private fun dist(p: Int, q: Int): Float {
    val r = ((p shr 16) and 255) - ((q shr 16) and 255)
    val g = ((p shr 8) and 255) - ((q shr 8) and 255)
    val b = (p and 255) - (q and 255)
    return sqrt(.3f * r * r + .59f * g * g + .11f * b * b)
}

private val sixteen = intArrayOf(0x000000, 0x800000, 0x008000, 0x808000, 0x000080, 0x800080, 0x008080, 0xC0C0C0, 0x808080, 0xFF0000, 0x00FF00, 0xFFFF00, 0x0000FF, 0xFF00FF, 0x00FFFF, 0xFFFFFF)
private val handheld = intArrayOf(0x1B2B1A, 0x3D5A32, 0x86A03C, 0xC9D770)
private val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

/** Old-computer effects. Each works on a grid set by [Digital.size], so preview and export show the same blocks. */
internal fun digital(img: Image, op: Digital): Image {
    val amount = op.amount.unit0()
    val size = op.size.unit0()
    if (amount == 0f) return img
    val cells = mix(480f, 70f, sqrt(size)).toInt()
    val k = cells.toFloat() / img.maxSide
    // Pinned to exact cells across, not to the photo's own pixels, so that every export size matches.
    val gw = max(1, Math.round(img.w * k))
    val gh = max(1, Math.round(img.h * k))
    return when (op.style) {
        DigitalStyle.PIXELS, DigitalStyle.SIXTEEN, DigitalStyle.HANDHELD, DigitalStyle.ONE_BIT -> {
            val g = img.resized(gw, gh)
            val pal = when (op.style) { DigitalStyle.SIXTEEN -> sixteen; DigitalStyle.HANDHELD -> handheld; else -> null }
            for (y in 0 until gh) for (x in 0 until gw) {
                val i = y * gw + x
                val p = g.px[i]
                val th = (bayer[(y % 4) * 4 + x % 4] + .5f) / 16 - .5f
                val q = when {
                    op.style == DigitalStyle.PIXELS -> p
                    pal != null -> {
                        val spread = if (op.style == DigitalStyle.HANDHELD) 60 else 90
                        fun ch(s: Int) = (((p shr s) and 255) + th * spread).toInt().coerceIn(0, 255)
                        val d = argb(255, ch(16), ch(8), ch(0))
                        if (op.style == DigitalStyle.HANDHELD) {
                            val l = luma(((d shr 16) and 255) / 255f, ((d shr 8) and 255) / 255f, (d and 255) / 255f)
                            pal[(l * 4).toInt().coerceIn(0, 3)]
                        } else pal.minByOrNull { dist(it, d) }!!
                    }
                    else -> if (luma(((p shr 16) and 255) / 255f, ((p shr 8) and 255) / 255f, (p and 255) / 255f) + th * .9f > .5f) 0xF4F1E8 else 0x14141C
                }
                g.px[i] = (p and 0xFF000000.toInt()) or (q and 0xFFFFFF)
            }
            img.mapRgb { c, x, y ->
                val q = g.px[min(gh - 1, y * gh / img.h) * gw + min(gw - 1, x * gw / img.w)]
                for (i in 0..2) c[i] = mix(c[i], ((q shr (16 - 8 * i)) and 255) / 255f, amount)
            }
        }
        DigitalStyle.JPEG -> {
            // Flattens each 8x8 block toward its average and keeps coarse colour, as heavy compression does.
            val fine = img.resized(gw, gh)
            val bw = (gw + 7) / 8
            val bh = (gh + 7) / 8
            val sum = FloatArray(bw * bh * 4)
            for (y in 0 until gh) for (x in 0 until gw) {
                val p = fine.px[y * gw + x]
                val j = (y / 8 * bw + x / 8) * 4
                sum[j] += ((p shr 16) and 255) / 255f; sum[j + 1] += ((p shr 8) and 255) / 255f; sum[j + 2] += (p and 255) / 255f; sum[j + 3] += 1f
            }
            val step = 5 - 2.5f * amount
            img.mapRgb { c, x, y ->
                val gx = min(gw - 1, x * gw / img.w)
                val gy = min(gh - 1, y * gh / img.h)
                val j = (gy / 8 * bw + gx / 8) * 4
                val p = fine.px[gy * gw + gx]
                val l = luma(((p shr 16) and 255) / 255f, ((p shr 8) and 255) / 255f, (p and 255) / 255f)
                val n = sum[j + 3]
                val bl = luma(sum[j], sum[j + 1], sum[j + 2]) / n
                val ring = Math.round((l - bl) * step * 4) / (step * 4)
                for (i in 0..2) c[i] = mix(c[i], sum[j + i] / n + ring, amount)
            }
        }
        DigitalStyle.SCREEN -> {
            val lines = mix(420f, 110f, size)
            val rows = lines * img.h / img.maxSide
            val cols = lines * img.w / img.maxSide
            val soft = img.softRgb(.006f)
            img.mapRgb { c, x, y ->
                val v = (y + .5f) / img.h
                val u = (x + .5f) / img.w
                val beam = .72f + .28f * cos(2 * PI.toFloat() * v * rows)
                val dot = u * cols * 3
                val edge = 1 - .45f * edgeFade(x, y, img.w, img.h)
                for (i in 0..2) {
                    val mask = .8f + .3f * cos(2 * PI.toFloat() * (dot - i) / 3)
                    val lit = (c[i] + soft[i].at(x, y, img.w, img.h) * .35f) * beam * mask * edge
                    c[i] = mix(c[i], lit * 1.05f, amount)
                }
            }
        }
        DigitalStyle.GLITCH -> {
            val bands = mix(60f, 12f, size)
            img.mapRgb { c, x, y ->
                val v = (y + .5f) / img.h
                val u = (x + .5f) / img.w
                val b = (v * bands).toInt()
                val jump = if (cellNoise(b, 3, op.seed) > .72f) (cellNoise(b, 9, op.seed) - .5f) * .16f * amount else 0f
                val split = .012f * amount
                for (i in 0..2) {
                    val sx = (((u + jump + (i - 1) * split) * img.w).toInt()).coerceIn(0, img.w - 1)
                    c[i] = ((img.px[y * img.w + sx] shr (16 - 8 * i)) and 255) / 255f
                }
            }
        }
    }
}

/** 1 inside a pattern's figure and 0 outside, with a soft edge [e]. Coordinates are in pattern tiles. */
private fun figure(style: PatternStyle, x: Float, y: Float, e: Float): Float {
    val fx = x - kotlin.math.floor(x)
    val fy = y - kotlin.math.floor(y)
    val row = kotlin.math.floor(y).toInt()
    fun inside(d: Float) = (.5f - d / e).coerceIn(0f, 1f) // d < 0 is inside
    return when (style) {
        PatternStyle.CHECKER -> {
            val a = inside(max(abs(fx - .25f), abs(fy - .25f)) - .25f)
            val b = inside(max(abs(fx - .75f), abs(fy - .75f)) - .25f)
            min(1f, a + b)
        }
        PatternStyle.DOTS -> inside(hypot(fx - .5f, fy - .5f) - .27f)
        PatternStyle.STRIPES -> { val d = x + y; val f = d - kotlin.math.floor(d); inside((abs(f - .5f) - .25f) * .7f) }
        PatternStyle.GRID -> inside(min(min(fx, 1 - fx), min(fy, 1 - fy)) - .05f)
        PatternStyle.BRICKS -> {
            val bx = (x * .5f + if (row % 2 == 0) 0f else .5f).let { it - kotlin.math.floor(it) } * 2
            1 - inside(min(min(bx, 2 - bx), min(fy, 1 - fy)) - .06f)
        }
        PatternStyle.WAVES -> inside(abs(fy - .5f - .18f * sin(x * 2 * PI.toFloat())) - .12f)
        PatternStyle.STARS -> {
            val ax = fx - .5f
            val ay = fy - .5f
            // Four-pointed sparkle.
            inside((sqrt(abs(ax)) + sqrt(abs(ay)) - .62f) * .5f)
        }
        PatternStyle.HEARTS -> {
            val hx = abs(fx - .5f) * 2.9f
            val hy = (.56f - fy) * 2.9f
            val q = hx * hx + hy * hy - .5f
            inside((q * q * q - hx * hx * hy * hy * hy) * 1.2f)
        }
    }
}

internal fun patternColor(style: PatternStyle, scale: Float, x: Int, y: Int, maxSide: Int): Float {
    val tiles = mix(40f, 5f, sqrt(scale.unit0()))
    val k = tiles / maxSide
    return figure(style, (x + .5f) * k, (y + .5f) * k, max(k * 1.5f, .004f))
}

internal fun pattern(img: Image, op: Pattern): Image {
    val o = op.opacity.unit0()
    val out = Image(img.w, img.h)
    parallelRows(img.h) { y ->
        for (x in 0 until img.w) {
            val f = patternColor(op.style, op.scale, x, y, img.maxSide)
            val p = img.px[y * img.w + x]
            out.px[y * img.w + x] = if (op.behind) {
                // Shows only where the photo has been cut out.
                over(over(op.back or 0xFF000000.toInt(), op.color or 0xFF000000.toInt(), f), p, 1f)
            } else {
                val q = over(p or 0xFF000000.toInt(), op.color or 0xFF000000.toInt(), f * o)
                (p and 0xFF000000.toInt()) or (q and 0xFFFFFF)
            }
        }
    }
    return out
}

/** A bright colour of the given hue, for sliders and swatches. */
fun hueColor(hue: Float): Int {
    val c = FloatArray(3)
    fromOklab(floatArrayOf(.72f, cos(hue / DEG) * .16f, sin(hue / DEG) * .16f), c)
    return argb(255, to8(c[0]), to8(c[1]), to8(c[2]))
}
