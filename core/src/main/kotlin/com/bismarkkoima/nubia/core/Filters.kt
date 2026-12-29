package com.bismarkkoima.nubia.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** A colour grade: per-channel lift, gamma and gain, then saturation and contrast. */
class Grade(
    val name: String, private val lift: FloatArray, private val gamma: FloatArray, private val gain: FloatArray,
    val saturation: Float, val contrast: Float,
) {
    internal val luts = Array(3) { c ->
        FloatArray(256) { (lift[c] + (gain[c] - lift[c]) * (it / 255f).pow(1 / gamma[c])).coerceIn(0f, 1f) }
    }

    internal fun apply(c: FloatArray, strength: Float) {
        val r = c[0]; val g = c[1]; val b = c[2]
        for (i in 0..2) c[i] = contrast(luts[i][to8(c[i])], contrast)
        saturate(c, saturation)
        c[0] = mix(r, c[0], strength); c[1] = mix(g, c[1], strength); c[2] = mix(b, c[2], strength)
    }
}

private fun f(a: Double, b: Double, c: Double) = floatArrayOf(a.toFloat(), b.toFloat(), c.toFloat())

val filmGrades = listOf(
    Grade("Coast", f(.02, .04, .08), f(1.0, 1.02, 1.08), f(1.0, .98, .95), .05f, .2f),
    Grade("Dune", f(.05, .03, .0), f(1.12, 1.03, .92), f(1.0, .97, .88), -.05f, .15f),
    Grade("Fern", f(.0, .05, .03), f(.96, 1.08, .98), f(.95, 1.0, .9), -.1f, .25f),
    Grade("Dusk", f(.06, .02, .1), f(1.05, .95, 1.1), f(1.0, .92, 1.0), .05f, .2f),
    Grade("Matte", f(.1, .1, .11), f(1.0, 1.0, 1.0), f(.94, .94, .93), -.25f, .05f),
    Grade("Vivid", f(.0, .0, .0), f(1.03, 1.0, 1.0), f(1.0, 1.0, 1.0), .3f, .4f),
)
val vintageGrades = listOf(
    Grade("Amber", f(.12, .07, .02), f(1.1, 1.0, .85), f(1.0, .93, .75), -.2f, .05f),
    Grade("Rose", f(.12, .05, .08), f(1.12, .95, 1.0), f(1.0, .88, .88), -.15f, .1f),
    Grade("Sepia", f(.1, .06, .02), f(1.08, 1.0, .88), f(1.0, .9, .72), -.8f, .1f),
    Grade("Teal", f(.02, .09, .12), f(.95, 1.02, 1.05), f(.92, .97, .9), -.2f, .15f),
    Grade("Faded", f(.16, .15, .14), f(1.05, 1.03, 1.0), f(.92, .9, .84), -.35f, 0f),
)
val retroGrades = listOf(
    Grade("Seventies", f(.1, .05, .02), f(1.15, 1.02, .85), f(1.0, .92, .78), .05f, .2f),
    Grade("Cross", f(.0, .02, .15), f(1.05, 1.1, .85), f(1.0, 1.0, .8), .2f, .35f),
    Grade("Polar", f(.05, .08, .12), f(.95, 1.02, 1.12), f(.95, 1.0, 1.0), -.1f, .2f),
    Grade("Cherry", f(.12, .0, .05), f(1.2, .92, .95), f(1.0, .9, .9), .1f, .25f),
)
val grungeGrades = listOf(
    Grade("Rust", f(.08, .03, .0), f(1.1, .95, .8), f(.95, .85, .65), -.3f, .45f),
    Grade("Slate", f(.02, .05, .08), f(.9, 1.0, 1.05), f(.85, .9, .92), -.45f, .5f),
    Grade("Moss", f(.02, .06, .0), f(.95, 1.08, .85), f(.88, .92, .7), -.35f, .45f),
    Grade("Plum", f(.08, .0, .08), f(1.05, .88, 1.05), f(.92, .8, .9), -.25f, .45f),
)

private fun <T> List<T>.pick(i: Int): T = this[((i % size) + size) % size]

private fun hash(x: Int, y: Int, seed: Int): Float {
    var h = x * 374761393 + y * 668265263 + seed * 1274126177
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 0xFFFFFF) / 16777215f
}

internal fun cellNoise(x: Int, y: Int, seed: Int) = hash(x, y, seed)

/** Smooth random values 0..1. */
internal fun noise(x: Float, y: Float, seed: Int): Float {
    val x0 = floor(x).toInt()
    val y0 = floor(y).toInt()
    val tx = x - x0
    val ty = y - y0
    val sx = tx * tx * (3 - 2 * tx)
    val sy = ty * ty * (3 - 2 * ty)
    return mix(
        mix(hash(x0, y0, seed), hash(x0 + 1, y0, seed), sx),
        mix(hash(x0, y0 + 1, seed), hash(x0 + 1, y0 + 1, seed), sx), sy,
    )
}

private fun clouds(x: Float, y: Float, seed: Int): Float {
    var sum = 0f
    var amp = .5f
    var f = 1f
    for (i in 0 until 5) { sum += noise(x * f, y * f, seed + i) * amp; amp *= .5f; f *= 2.1f }
    return sum / .97f
}

/** Grain cells are a fixed share of the photo, so preview and export match. */
private fun grain(c: FloatArray, x: Int, y: Int, k: Float, amount: Float) {
    if (amount <= 0f) return
    val l = luma(c[0], c[1], c[2])
    val n = (noise(x * k, y * k, 7) + noise(x * k * .5f, y * k * .5f, 8) - 1f) * amount * .3f * (.35f + 2.6f * l * (1 - l))
    for (i in 0..2) c[i] += n
}

internal fun edgeFade(x: Int, y: Int, w: Int, h: Int): Float =
    smoothstep(.35f, 1.05f, hypot((x + .5f) / w * 2 - 1, (y + .5f) / h * 2 - 1) * .78f)

internal fun film(img: Image, op: Film): Image {
    val g = filmGrades.pick(op.style)
    val s = op.strength.unit0()
    val gr = op.grain.unit0()
    val k = 1400f / img.maxSide
    return img.mapRgb { c, x, y -> g.apply(c, s); grain(c, x, y, k, gr) }
}

internal fun vintage(img: Image, op: Vintage): Image {
    val g = vintageGrades.pick(op.style)
    val s = op.strength.unit0()
    val v = op.vignette.unit0()
    return img.mapRgb { c, x, y ->
        g.apply(c, s)
        val d = 1 - v * .8f * edgeFade(x, y, img.w, img.h)
        for (i in 0..2) c[i] *= d
    }
}

internal fun retro(img: Image, op: Retro): Image {
    val g = retroGrades.pick(op.style)
    val s = op.strength.unit0()
    val leak = op.lightLeak.unit0()
    val scr = op.scratches.unit0()
    val rnd = Random(op.seed)
    val side = rnd.nextInt(4)
    val pos = rnd.nextFloat()
    val lx = when (side) { 0 -> -.05f; 1 -> 1.05f; else -> pos }
    val ly = when (side) { 2 -> -.05f; 3 -> 1.05f; else -> pos }
    // Each scratch: x, lean, wobble seed, first y, last y, brightness.
    val lines = Array((scr * 24).toInt()) {
        val top = rnd.nextFloat() * .8f
        floatArrayOf(rnd.nextFloat(), (rnd.nextFloat() - .5f) * .06f, rnd.nextInt(1000).toFloat(), top, top + .1f + rnd.nextFloat() * .7f, .3f + .5f * rnd.nextFloat())
    }
    val hair = max(1.2f / img.w, .0009f)
    return img.mapRgb { c, x, y ->
        g.apply(c, s)
        val u = (x + .5f) / img.w
        val v = (y + .5f) / img.h
        if (leak > 0f) {
            val d = hypot(u - lx, v - ly) + (noise(u * 3, v * 3, op.seed) - .5f) * .25f
            val m = (1 - smoothstep(0f, .75f, d)) * leak
            c[0] = 1 - (1 - c[0]) * (1 - m * .95f)
            c[1] = 1 - (1 - c[1]) * (1 - m * m * .55f)
            c[2] = 1 - (1 - c[2]) * (1 - m * m * .2f)
        }
        for (l in lines) if (v > l[3] && v < l[4]) {
            val d = abs(u - (l[0] + l[1] * v + (noise(v * 14, l[2], op.seed) - .5f) * .006f))
            if (d < hair) { val a = l[5] * scr * (1 - d / hair); for (i in 0..2) c[i] = mix(c[i], 1f, a) }
        }
    }
}

internal fun grunge(img: Image, op: Grunge): Image {
    val g = grungeGrades.pick(op.style)
    val s = op.strength.unit0()
    val t = op.texture.unit0()
    val k = 1f / img.maxSide
    return img.mapRgb { c, x, y ->
        g.apply(c, s)
        val n = clouds(x * k * 7, y * k * 7, op.seed)
        val speck = smoothstep(.62f, .8f, clouds(x * k * 60, y * k * 60, op.seed + 50))
        val stain = mix(1f, .35f + 1.15f * n, t * .9f) * (1 - .75f * t * edgeFade(x, y, img.w, img.h) * (.5f + n))
        for (i in 0..2) c[i] = mix(c[i] * stain, .85f, speck * t * .35f)
    }
}

internal fun blackWhite(img: Image, op: BlackWhite): Image {
    val w = op.filter
    val g = 2f.pow(-op.brightness.unit() * 1.2f)
    val k = op.contrast.unit()
    val gr = op.grain.unit0()
    val v = op.vignette.unit0()
    val gk = 1400f / img.maxSide
    return img.mapRgb { c, x, y ->
        val l = contrast((c[0] * w.r + c[1] * w.g + c[2] * w.b).coerceIn(0f, 1f).pow(g), k) *
            (if (v > 0f) 1 - v * .85f * edgeFade(x, y, img.w, img.h) else 1f)
        c[0] = l; c[1] = l; c[2] = l
        grain(c, x, y, gk, gr)
    }
}

internal fun vignette(img: Image, op: Vignette): Image {
    val r = .15f + op.size.unit0() * .7f
    val half = hypot(img.w.toFloat(), img.h.toFloat()) / 2
    val outer = op.outer.unit()
    val inner = op.inner.unit()
    return img.mapRgb { c, x, y ->
        val d = hypot(x + .5f - op.x * img.w, y + .5f - op.y * img.h) / half
        val k = 2f.pow(mix(inner, outer * 1.8f, smoothstep(r * .5f, r + .45f, d)))
        for (i in 0..2) c[i] *= k
    }
}

internal fun lensBlur(img: Image, op: LensBlur): Image {
    val b = op.blur.unit0()
    if (b == 0f) return img
    // Blending between two blur levels hides the double image that one level would show.
    val half = img.softRgb(.004f + .008f * b, 1024)
    val full = img.softRgb(.006f + .024f * b, 512)
    val a = op.angle * PI.toFloat() / 180f
    val nx = -sin(a)
    val ny = cos(a)
    val r = op.size.unit0() * .5f
    val tr = .02f + op.transition.unit0() * .4f
    return img.mapRgb { c, x, y ->
        val dx = (x + .5f - op.x * img.w) / img.maxSide
        val dy = (y + .5f - op.y * img.h) / img.maxSide
        val d = if (op.linear) abs(dx * nx + dy * ny) else hypot(dx, dy)
        val m = smoothstep(r, r + tr, d)
        if (m > 0f) for (i in 0..2) {
            val h = half[i].at(x, y, img.w, img.h)
            c[i] = if (m < .5f) mix(c[i], h, m * 2) else mix(h, full[i].at(x, y, img.w, img.h), m * 2 - 1)
        }
    }
}
