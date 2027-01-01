package com.bismarkkoima.nubia.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

private const val R = 3 // Patches are 7 by 7.
private const val NEARNESS = 1300f

/**
 * Fills a hole by copying from the rest of the picture, so that every small patch of the filled area looks like one that exists.
 * It works from a tiny copy up to a small one, and returns where each pixel of the small one is copied from.
 * (PatchMatch search inside a multi-scale completion loop.)
 */
private class Filler(private val rnd: Random = Random(7)) {
    class Level(val w: Int, val h: Int, val rgb: FloatArray, val hole: BooleanArray)
    class Result(val w: Int, val h: Int, val from: IntArray)

    fun run(img: Image, hole: BooleanArray): Result? {
        var top = Level(img.w, img.h, FloatArray(img.px.size * 3) { ((img.px[it / 3] shr (16 - 8 * (it % 3))) and 255).toFloat() }, hole)
        val levels = mutableListOf(top)
        // The smallest copy still needs room for plenty of whole patches.
        while (max(top.w, top.h) > 100 && min(top.w, top.h) > 60) { top = half(top); levels += top }
        var from: IntArray? = null
        var prev: Level? = null
        for (l in levels.asReversed()) {
            val good = sources(l) ?: continue
            val start = IntArray(l.w * l.h) { -1 }
            val p = prev
            val f = from
            if (p != null && f != null) for (i in start.indices) {
                val px = min(i % l.w / 2, p.w - 1)
                val py = min(i / l.w / 2, p.h - 1)
                val s = f[py * p.w + px]
                if (s < 0) continue
                val x = (s % p.w - px) * 2 + i % l.w
                val y = (s / p.w - py) * 2 + i / l.w
                if (x in 0 until l.w && y in 0 until l.h && good[y * l.w + x]) start[i] = y * l.w + x
            } else grow(l, good, start)
            from = solve(l, good, start, p != null, if (l === levels[0]) 2 else if (max(l.w, l.h) > 120) 4 else 10)
            prev = l
        }
        return from?.let { Result(img.w, img.h, it) }?.takeIf { prev === levels[0] }
    }

    private fun half(l: Level): Level {
        val w = (l.w + 1) / 2
        val h = (l.h + 1) / 2
        val rgb = FloatArray(w * h * 3)
        val hole = BooleanArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            var n = 0
            var all = 0
            val i = y * w + x
            for (yy in 2 * y..min(2 * y + 1, l.h - 1)) for (xx in 2 * x..min(2 * x + 1, l.w - 1)) {
                val j = yy * l.w + xx
                all++
                if (l.hole[j]) continue
                n++
                for (c in 0..2) rgb[i * 3 + c] += l.rgb[j * 3 + c]
            }
            if (n > 0) for (c in 0..2) rgb[i * 3 + c] /= n.toFloat()
            hole[i] = n < all
        }
        return Level(w, h, rgb, hole)
    }

    /** Places whose whole patch is known. Null when the picture has too few of them to copy from. */
    private fun sources(l: Level): BooleanArray? {
        for (r in intArrayOf(R, 1)) {
            val ok = BooleanArray(l.w * l.h)
            var n = 0
            for (y in r until l.h - r) for (x in r until l.w - r) {
                var good = true
                for (yy in y - r..y + r) for (xx in x - r..x + r) if (l.hole[yy * l.w + xx]) good = false
                if (good) { ok[y * l.w + x] = true; n++ }
            }
            if (n >= 20) return ok
        }
        return null
    }

    /**
     * A first guess for the smallest copy. Works inward from the edge, each time copying the spot whose surroundings fit best.
     * Blending colours inward instead would give in-between colours, which then match the wrong things.
     */
    private fun grow(l: Level, good: BooleanArray, from: IntArray) {
        val known = FloatArray(l.hole.size) { if (l.hole[it]) 0f else 1f }
        val pool = good.indices.filter { good[it] }.toIntArray()
        var left = l.hole.indices.filter { l.hole[it] }
        while (left.isNotEmpty()) {
            fun support(i: Int): Float {
                var n = 0f
                val x = i % l.w
                val y = i / l.w
                for (yy in max(0, y - R)..min(l.h - 1, y + R)) for (xx in max(0, x - R)..min(l.w - 1, x + R)) n += known[yy * l.w + xx]
                return n
            }
            val score = left.associateWith { support(it) }
            val most = score.values.max()
            if (most <= 0f) return
            for (t in left.filter { score.getValue(it) >= most * .9f }) {
                var best = Float.MAX_VALUE / 100
                for (s in pool) { val e = cost(l, known, t, s, best); if (e < best) { best = e; from[t] = s } }
                if (from[t] < 0) from[t] = pool[0]
                for (c in 0..2) l.rgb[t * 3 + c] = l.rgb[from[t] * 3 + c]
                known[t] = .6f
            }
            left = left.filter { known[it] == 0f }
        }
    }

    private fun cost(l: Level, sure: FloatArray, t: Int, s: Int, best: Float): Float {
        val tx = t % l.w; val ty = t / l.w; val sx = s % l.w; val sy = s / l.w
        var sum = 0f
        var n = 0f
        // Between equal matches the nearer one wins, since light and texture change across a photo, and most from top to bottom.
        val far = ((tx - sx) * (tx - sx) + 3 * (ty - sy) * (ty - sy)).toFloat() / (l.w * l.w + l.h * l.h) * NEARNESS
        if (far > best) return Float.MAX_VALUE
        for (v in -R..R) {
            if (ty + v !in 0 until l.h || sy + v !in 0 until l.h) continue
            for (u in -R..R) {
                if (tx + u !in 0 until l.w || sx + u !in 0 until l.w) continue
                val a = (ty + v) * l.w + tx + u
                val b = (sy + v) * l.w + sx + u
                val k = sure[a]
                val d0 = l.rgb[a * 3] - l.rgb[b * 3]
                val d1 = l.rgb[a * 3 + 1] - l.rgb[b * 3 + 1]
                val d2 = l.rgb[a * 3 + 2] - l.rgb[b * 3 + 2]
                sum += (d0 * d0 + d1 * d1 + d2 * d2) * k
                n += k
            }
            // Sure enough to lose already.
            if (sum > best * 49) return Float.MAX_VALUE
        }
        return if (n > 0f) sum / n + far else Float.MAX_VALUE
    }

    private fun solve(l: Level, good: BooleanArray, from: IntArray, filled: Boolean, rounds: Int): IntArray {
        // Every pixel whose patch touches the hole needs a match.
        val need = BooleanArray(l.hole.size)
        for (i in l.hole.indices) if (l.hole[i]) {
            val x = i % l.w
            val y = i / l.w
            for (yy in max(0, y - R)..min(l.h - 1, y + R)) for (xx in max(0, x - R)..min(l.w - 1, x + R)) need[yy * l.w + xx] = true
        }
        val targets = need.indices.filter { need[it] }.toIntArray()
        if (targets.isEmpty()) return from
        val pool = good.indices.filter { good[it] }.toIntArray()
        for (t in targets) if (from[t] < 0) from[t] = pool[rnd.nextInt(pool.size)]
        // Real pixels count fully and guessed ones less, the further in they lie.
        val sure = FloatArray(l.hole.size) { if (l.hole[it]) 0f else 1f }
        var edge = l.hole.indices.filter { l.hole[it] }
        var k = .8f
        while (edge.isNotEmpty()) {
            val now = edge.filter { i ->
                val x = i % l.w
                val y = i / l.w
                (x > 0 && sure[i - 1] > 0) || (x < l.w - 1 && sure[i + 1] > 0) || (y > 0 && sure[i - l.w] > 0) || (y < l.h - 1 && sure[i + l.w] > 0)
            }
            if (now.isEmpty()) break
            for (i in now) sure[i] = k
            k = max(.05f, k * .88f)
            edge = edge.filter { sure[it] == 0f }
        }
        if (filled) vote(l, from, need, sure, null)
        val err = FloatArray(l.hole.size)
        repeat(rounds) { round ->
            for (t in targets) err[t] = cost(l, sure, t, from[t], Float.MAX_VALUE / 100)
            repeat(3) { pass ->
                val back = pass % 2 == 1
                val dir = if (back) 1 else -1
                for (n in targets.indices) {
                    val t = targets[if (back) targets.size - 1 - n else n]
                    val x = t % l.w
                    val y = t / l.w
                    fun attempt(sx: Int, sy: Int) {
                        if (sx !in 0 until l.w || sy !in 0 until l.h) return
                        val s = sy * l.w + sx
                        if (!good[s] || s == from[t]) return
                        val e = cost(l, sure, t, s, err[t])
                        if (e < err[t]) { err[t] = e; from[t] = s }
                    }
                    if (x + dir in 0 until l.w && need[t + dir]) { val s = from[t + dir]; attempt(s % l.w - dir, s / l.w) }
                    if (y + dir in 0 until l.h && need[t + dir * l.w]) { val s = from[t + dir * l.w]; attempt(s % l.w, s / l.w - dir) }
                    var r = if (round == 0) max(l.w, l.h) else max(l.w, l.h) / 8
                    while (r >= 1) {
                        attempt(from[t] % l.w + rnd.nextInt(-r, r + 1), from[t] / l.w + rnd.nextInt(-r, r + 1))
                        r /= 2
                    }
                }
            }
            vote(l, from, need, sure, err)
        }
        return from
    }

    /** Each hole pixel becomes the average of what the patches over it would put there, the best matches most. */
    private fun vote(l: Level, from: IntArray, need: BooleanArray, sure: FloatArray, err: FloatArray?) {
        val out = l.rgb.copyOf()
        val scale = if (err == null) 1f else {
            val e = need.indices.filter { need[it] }.map { err[it] }.sorted()
            1f / max(4f, e[e.size * 3 / 4])
        }
        parallelRows(l.h) { y ->
            for (x in 0 until l.w) {
                val i = y * l.w + x
                if (!l.hole[i]) continue
                var n = 0f; var r = 0f; var g = 0f; var b = 0f
                for (v in -R..R) for (u in -R..R) {
                    if (x + u !in 0 until l.w || y + v !in 0 until l.h) continue
                    val t = (y + v) * l.w + x + u
                    if (!need[t]) continue
                    val sx = from[t] % l.w - u
                    val sy = from[t] / l.w - v
                    if (sx !in 0 until l.w || sy !in 0 until l.h) continue
                    val s = sy * l.w + sx
                    if (l.hole[s]) continue
                    val k = (if (err == null) 1f else kotlin.math.exp(-min(err[t] * scale, 12f) * 2)) * sure[t] + 1e-6f
                    n += k; r += l.rgb[s * 3] * k; g += l.rgb[s * 3 + 1] * k; b += l.rgb[s * 3 + 2] * k
                }
                if (n > 0f) { out[i * 3] = r / n; out[i * 3 + 1] = g / n; out[i * 3 + 2] = b / n }
            }
        }
        out.copyInto(l.rgb)
    }
}

/**
 * How much to lighten or darken each copied pixel so that copies meet each other, and the photo around them, without a step.
 * Keeps the differences between neighbours that the copied places have (Poisson blending), solved on the small copy.
 */
private fun matchTones(s: Image, hole: BooleanArray, from: IntArray): Array<FloatArray> {
    // A small step is a change of light and is worth matching. A large one is an edge, and matching it would smear colour.
    fun calm(d: Float) = d * kotlin.math.exp(-(d / 28f) * (d / 28f))
    val w = s.w
    val todo = hole.indices.filter { hole[it] && from[it] >= 0 }.toIntArray()
    return Array(3) { c ->
        fun at(i: Int) = ((s.px[i] shr (16 - 8 * c)) and 255).toFloat()
        val e = FloatArray(hole.size)
        for (i in e.indices) if (!hole[i] && from[i] >= 0) e[i] = calm(at(i) - at(from[i]))
        // For each pixel and side: what to add to the neighbour's correction. NaN means there is no neighbour.
        val step = FloatArray(todo.size * 4) { Float.NaN }
        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)
        for (n in todo.indices) for (d in 0..3) {
            val q = todo[n]
            val x = q % w + dx[d]
            val y = q / w + dy[d]
            if (x !in 0 until w || y !in 0 until s.h) continue
            val p = y * w + x
            if (from[p] < 0) continue
            val move = dy[d] * w + dx[d]
            fun inside(i: Int, sx: Int, sy: Int) = i % w + sx in 0 until w && i / w + sy in 0 until s.h
            val fq = from[q]
            val fp = from[p]
            var g = 0f
            var k = 0
            if (inside(fq, dx[d], dy[d]) && !hole[fq + move]) { g += at(fq) - at(fq + move); k++ }
            if (inside(fp, -dx[d], -dy[d]) && !hole[fp - move]) { g += at(fp - move) - at(fp); k++ }
            step[n * 4 + d] = calm((if (k > 0) g / k else 0f) - (at(fq) - at(fp)))
        }
        repeat(160) {
            for (n in todo.indices) {
                val q = todo[n]
                var sum = 0f
                var k = 0
                for (d in 0..3) { val v = step[n * 4 + d]; if (!v.isNaN()) { sum += e[q + dy[d] * w + dx[d]] + v; k++ } }
                // The slight pull towards zero stops small errors adding up across a wide area.
                if (k > 0) e[q] += 1.85f * (sum / k * .99f - e[q])
            }
        }
        for (i in e.indices) e[i] = e[i].coerceIn(-30f, 30f)
        e
    }
}

/**
 * Fills where [hole] is above zero, and blends by it at the edges. The search always runs on a copy [side] pixels long,
 * so the preview and the export copy from the same places.
 */
internal fun fillHole(img: Image, hole: Plane, side: Int): Image? {
    val s = img.fittedTo(side)
    val bad = BooleanArray(s.px.size) { hole.at(it % s.w, it / s.w, s.w, s.h) > .004f }
    // One more pixel all round, since shrinking mixes the object into its neighbours.
    val wide = BooleanArray(bad.size) { i ->
        val x = i % s.w
        val y = i / s.w
        bad[i] || (x > 0 && bad[i - 1]) || (x < s.w - 1 && bad[i + 1]) || (y > 0 && bad[i - s.w]) || (y < s.h - 1 && bad[i + s.w])
    }
    if (wide.none { it }) return img
    val m = Filler().run(s, wide) ?: return null
    val tone = matchTones(s, wide, m.from)
    val kx = img.w.toFloat() / s.w
    val ky = img.h.toFloat() / s.h
    return img.mapRgb { c, x, y ->
        val a = hole.at(x, y, img.w, img.h)
        if (a > 0f) {
            val fx = ((x + .5f) / kx - .5f).coerceIn(0f, s.w - 1f)
            val fy = ((y + .5f) / ky - .5f).coerceIn(0f, s.h - 1f)
            val x0 = fx.toInt()
            val y0 = fy.toInt()
            var n = 0f; var r = 0f; var g = 0f; var b = 0f
            for (v in 0..1) for (u in 0..1) {
                val qx = min(x0 + u, s.w - 1)
                val qy = min(y0 + v, s.h - 1)
                val f = m.from[qy * s.w + qx]
                if (f < 0) continue
                val k = abs(1 - u - (fx - x0)) * abs(1 - v - (fy - y0)) + 1e-5f
                val sx = (x + (f % s.w - qx) * kx).roundToInt().coerceIn(0, img.w - 1)
                val sy = (y + (f / s.w - qy) * ky).roundToInt().coerceIn(0, img.h - 1)
                val p = img.px[sy * img.w + sx]
                val q = qy * s.w + qx
                n += k
                r += (((p shr 16) and 255) + tone[0][q]) * k
                g += (((p shr 8) and 255) + tone[1][q]) * k
                b += ((p and 255) + tone[2][q]) * k
            }
            if (n > 0f) {
                val t = smoothstep(0f, .5f, a)
                c[0] = mix(c[0], r / n / 255f, t); c[1] = mix(c[1], g / n / 255f, t); c[2] = mix(c[2], b / n / 255f, t)
            }
        }
    }
}

/** Takes painted things out of the photo and rebuilds what would be behind them. */
internal fun erase(img: Image, op: Erase): Image {
    val s = op.strokes.filter { it.points.size >= 2 }
    if (s.isEmpty()) return img
    // When nearly everything is painted there is nothing to copy from, so the photo stays as it is.
    return fillHole(img, strokeMask(s, img.w, img.h), 360) ?: img
}

/** Adds room around the photo. */
internal fun expand(img: Image, op: Expand): Image {
    fun side(v: Float, of: Int) = (v.unit0() * .5f * of).roundToInt()
    val l = side(op.left, img.w)
    val t = side(op.top, img.h)
    val w = img.w + l + side(op.right, img.w)
    val h = img.h + t + side(op.bottom, img.h)
    if (w == img.w && h == img.h) return img
    val out = Image(w, h)
    fun turn(v: Int, n: Int): Int { val p = ((v % (2 * n)) + 2 * n) % (2 * n); return if (p < n) p else 2 * n - 1 - p }
    val color = op.color or 0xFF000000.toInt()
    parallelRows(h) { y ->
        for (x in 0 until w) out.px[y * w + x] =
            if (op.fill == ExpandFill.COLOR && (x < l || y < t || x >= l + img.w || y >= t + img.h)) color
            else img.px[turn(y - t, img.h) * img.w + turn(x - l, img.w)]
    }
    if (op.fill != ExpandFill.SMART) return out
    // The mask has a soft edge a little inside the photo, which hides the join.
    val k = min(1f, 1024f / out.maxSide)
    val mw = max(1, (w * k).roundToInt())
    val mh = max(1, (h * k).roundToInt())
    val soft = max(1f, .004f * max(mw, mh))
    val mask = Plane(mw, mh)
    for (y in 0 until mh) for (x in 0 until mw) {
        val fx = (x + .5f) / k
        val fy = (y + .5f) / k
        fun gap(d: Float, on: Boolean) = if (on) d * k else Float.MAX_VALUE
        val d = min(min(gap(fx - l, l > 0), gap(l + img.w - fx, l + img.w < w)), min(gap(fy - t, t > 0), gap(t + img.h - fy, t + img.h < h)))
        mask.v[y * mw + x] = 1 - smoothstep(0f, soft, d)
    }
    return fillHole(out, mask, 300) ?: out
}
