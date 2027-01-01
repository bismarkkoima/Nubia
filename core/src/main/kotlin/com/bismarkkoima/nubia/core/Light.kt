package com.bismarkkoima.nubia.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private fun screen(a: Float, b: Float) = 1 - (1 - a.coerceIn(0f, 1f)) * (1 - b.coerceIn(0f, 1f))

/** Only the light above [from], still in colour. The lower [from] is, the more of the photo shines. */
private fun brightParts(img: Image, from: Float, side: Int = 768): Array<Plane> {
    val s = img.fittedTo(side)
    val out = Array(3) { Plane(s.w, s.h) }
    parallelRows(s.h) { y ->
        for (i in y * s.w until (y + 1) * s.w) {
            val p = s.px[i]
            val r = ((p shr 16) and 255) / 255f; val g = ((p shr 8) and 255) / 255f; val b = (p and 255) / 255f
            val m = smoothstep(from, min(1f, from + .3f), max(luma(r, g, b), max(r, max(g, b)) * .85f)) * (p ushr 24) / 255f
            out[0].v[i] = r * m; out[1].v[i] = g * m; out[2].v[i] = b * m
        }
    }
    return out
}

/** Lights shine past their edges: a tight, a middle and a wide halo, as from a mist filter on a lens. */
internal fun bloom(img: Image, op: Bloom): Image {
    val a = op.amount.unit0()
    if (a == 0f) return img
    val bright = brightParts(img, .92f - .62f * op.reach.unit0())
    val side = bright[0].let { max(it.w, it.h) }
    val size = .3f + op.size.unit0() * 1.4f
    val halo = Array(3) { c ->
        val layers = listOf(.008f to .45f, .03f to .55f, .09f to .6f).map { (r, k) -> bright[c].blurred(r * size * side) to k }
        Plane(bright[c].w, bright[c].h, FloatArray(bright[c].v.size) { i -> layers.sumOf { (p, k) -> (p.v[i] * k).toDouble() }.toFloat() })
    }
    val w = op.warmth.unit()
    val tint = floatArrayOf(1 + .25f * w, 1f, 1 - .35f * w)
    return img.mapRgb { c, x, y -> for (i in 0..2) c[i] = screen(c[i], halo[i].at(x, y, img.w, img.h) * tint[i] * a) }
}

/** The red-orange fringe around lights on film, where light bounces back off the film's base. */
internal fun halation(img: Image, op: Halation): Image {
    val a = op.amount.unit0()
    if (a == 0f) return img
    val from = .95f - .5f * op.reach.unit0()
    val bright = brightParts(img, from, 1024).let { p -> Plane(p[0].w, p[0].h, FloatArray(p[0].v.size) { luma(p[0].v[it], p[1].v[it], p[2].v[it]) }) }
    val side = max(bright.w, bright.h)
    val size = .3f + op.size.unit0() * 1.4f
    val near = bright.blurred(.006f * size * side)
    val far = bright.blurred(.02f * size * side)
    val amber = op.amber.unit0()
    return img.mapRgb { c, x, y ->
        val l = luma(c[0], c[1], c[2])
        // The light itself stays white. The fringe shows where it meets something darker.
        val k = (near.at(x, y, img.w, img.h) * .9f + far.at(x, y, img.w, img.h) * .8f) * a * (1 - .8f * smoothstep(from - .1f, 1f, l))
        c[0] = screen(c[0], k)
        c[1] = screen(c[1], k * mix(.16f, .5f, amber))
        c[2] = screen(c[2], k * mix(.05f, .1f, amber))
    }
}

/** Red and blue land apart, as through a cheap lens. A negative amount pulls them the other way, to correct a real lens. */
internal fun fringe(img: Image, op: Fringe): Image {
    val a = op.amount.unit() * .02f
    if (a == 0f) return img
    val t = op.angle * PI.toFloat() / 180f
    val dx = cos(t) * a * .5f * img.maxSide
    val dy = sin(t) * a * .5f * img.maxSide
    val cx = img.w / 2f
    val cy = img.h / 2f
    val half = hypot(cx, cy)
    return img.mapRgb { c, x, y ->
        val ox: Float
        val oy: Float
        if (op.shift) { ox = dx; oy = dy } else {
            val u = x + .5f - cx
            val v = y + .5f - cy
            val k = a * min(1f, hypot(u, v) / half * 1.2f)
            ox = u * k; oy = v * k
        }
        c[0] = ((img.sample(x - ox, y - oy) shr 16) and 255) / 255f
        c[2] = (img.sample(x + ox, y + oy) and 255) / 255f
    }
}

/** Camera looks for the flash tool. The names are ours. */
val flashGrades = listOf(
    Grade("House party", fl(.0, .0, .0), fl(1.05, 1.0, .95), fl(1.0, .985, .94), .14f, .3f),
    Grade("Mall 2004", fl(.0, .01, .03), fl(.97, 1.0, 1.06), fl(.98, 1.0, 1.0), .08f, .28f),
    Grade("Bubblegum", fl(.05, .0, .05), fl(1.1, .96, 1.04), fl(1.0, .96, 1.0), .12f, .18f),
    Grade("Night bus", fl(.0, .03, .01), fl(.95, 1.05, .93), fl(.97, 1.0, .9), .0f, .35f),
    Grade("Backstage", fl(.03, .0, .0), fl(1.14, .96, .85), fl(1.0, .94, .82), .1f, .35f),
    Grade("Passport", fl(.0, .0, .0), fl(1.0, 1.0, 1.0), fl(1.0, 1.0, 1.0), -.05f, .15f),
)

private fun fl(a: Double, b: Double, c: Double) = floatArrayOf(a.toFloat(), b.toFloat(), c.toFloat())

/**
 * A small camera with its flash on. Things near the flash's centre are lit from the front, and light falls off around it.
 * Dark areas take little light, because in a real photo they are usually further away.
 */
internal fun flash(img: Image, op: Flash): Image {
    val s = op.strength.unit0()
    val fall = op.falloff.unit0()
    val crisp = op.crisp.unit0()
    val look = op.look.unit0()
    val g = flashGrades[((op.style % flashGrades.size) + flashGrades.size) % flashGrades.size]
    val soft = img.softLuma(.02f)
    val fine = if (crisp > 0f) img.softLuma(.0016f, 1280) else null
    val shine = if (s > 0f) brightParts(img, .6f) .map { it.blurred(.012f * max(it.w, it.h)) } else null
    val cx = op.x * img.w
    val cy = op.y * img.h
    val r = img.maxSide * .62f
    return img.mapRgb { c, x, y ->
        val near = 1 - smoothstep(.15f, 1f, hypot(x + .5f - cx, y + .5f - cy) / r)
        val l = soft.at(x, y, img.w, img.h)
        val lit = s * near * smoothstep(.04f, .42f, l)
        if (fine != null) {
            val v = luma(c[0], c[1], c[2])
            scaleTo(c, v, v + ((v - fine.at(x, y, img.w, img.h)) * crisp * 1.5f).coerceIn(-.2f, .2f))
        }
        // Adds light as a flash does, with a shoulder that stops bright skin from burning out.
        val k = 1 + 1.5f * lit
        for (i in 0..2) { val v = c[i].coerceIn(0f, 1f); c[i] = v * k / (1 + v * (k - 1)) }
        val dark = 1 - fall * .75f * (1 - near) * (1 - .35f * l)
        for (i in 0..2) c[i] *= dark
        if (shine != null) for (i in 0..2) c[i] = screen(c[i], shine[i].at(x, y, img.w, img.h) * .22f * lit)
        g.apply(c, look)
    }
}

/** Averages each pixel with neighbours of a similar brightness and colour, so that noise goes and edges stay. */
internal fun denoise(img: Image, op: Denoise): Image {
    val smooth = op.smooth.unit0()
    val color = op.color.unit0()
    if (smooth == 0f && color == 0f) return img
    val step = max(1, (img.maxSide / 2000f).roundToInt())
    val sl = 1 / (2 * (.015f + .09f * smooth).let { it * it })
    val sc = 1 / (2 * (.05f + .2f * color).let { it * it })
    fun table(s: Float) = FloatArray(256) { kotlin.math.exp(-(it / 255f) * (it / 255f) * s) }
    val tl = table(sl)
    val tc = table(sc)
    val n = 3
    val space = FloatArray((2 * n + 1) * (2 * n + 1)) { val u = it % (2 * n + 1) - n; val v = it / (2 * n + 1) - n; kotlin.math.exp(-(u * u + v * v) / 8f) }
    val keep = 1 - op.detail.unit0() * .6f
    val px = img.px
    val w = img.w
    fun lum(p: Int) = (77 * ((p shr 16) and 255) + 150 * ((p shr 8) and 255) + 29 * (p and 255)) shr 8
    return img.mapRgb { c, x, y ->
        val l0 = lum(px[y * w + x])
        var wl = 0f; var l = 0f; var wc = 0f; var r = 0f; var b = 0f
        for (v in -n..n) {
            val yy = (y + v * step).coerceIn(0, img.h - 1) * w
            for (u in -n..n) {
                val p = px[yy + (x + u * step).coerceIn(0, w - 1)]
                val q = lum(p)
                val d = kotlin.math.abs(q - l0)
                val k = space[(v + n) * (2 * n + 1) + u + n]
                val a = k * tl[d]
                wl += a; l += a * q
                val e = k * tc[d]
                wc += e; r += e * (((p shr 16) and 255) - q); b += e * ((p and 255) - q)
            }
        }
        // Brightness and colour are cleaned apart, since colour blotches can go without hurting detail.
        val y0 = luma(c[0], c[1], c[2])
        val y1 = mix(y0, l / wl / 255f, smooth * keep)
        val cr = mix(c[0] - y0, r / wc / 255f, color)
        val cb = mix(c[2] - y0, b / wc / 255f, color)
        c[0] = y1 + cr
        c[2] = y1 + cb
        c[1] = y1 - (.299f * cr + .114f * cb) / .587f
    }
}

/**
 * Turns a head a little, by treating the oval at ([HeadPose.x], [HeadPose.y]) as a rounded shape and looking at it from another side.
 * The shift fades to nothing at the oval's rim, and is kept small enough that the picture never folds over itself.
 */
internal fun headPose(img: Image, op: HeadPose): Image {
    val turn = sin(op.turn.unit() * .32f)
    val nod = sin(op.nod.unit() * .28f)
    val tilt = op.tilt.unit() * .3f
    if (turn == 0f && nod == 0f && tilt == 0f) return img
    val rx = max(4f, (.05f + op.size.unit0() * .45f) * img.maxSide * .8f)
    val ry = rx * 1.3f
    val cx = op.x * img.w
    val cy = op.y * img.h
    val out = Image(img.w, img.h)
    parallelRows(img.h) { y ->
        for (x in 0 until img.w) {
            val u = (x + .5f - cx) / rx
            val v = (y + .5f - cy) / ry
            val d = u * u + v * v
            val i = y * img.w + x
            if (d >= 1f) { out.px[i] = img.px[i]; continue }
            val z = (1 - d) * (1 - d)
            val a = -tilt * z
            val px = (x + .5f - cx) * cos(a) - (y + .5f - cy) * sin(a)
            val py = (x + .5f - cx) * sin(a) + (y + .5f - cy) * cos(a)
            out.px[i] = img.sample(cx + px - turn * z * rx - .5f, cy + py + nod * z * ry - .5f)
        }
    }
    return out
}
