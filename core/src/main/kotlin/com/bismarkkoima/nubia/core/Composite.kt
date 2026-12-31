package com.bismarkkoima.nubia.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun blend(mode: BlendMode, b: Float, t: Float): Float = when (mode) {
    BlendMode.NORMAL -> t
    BlendMode.LIGHTEN -> max(b, t)
    BlendMode.DARKEN -> min(b, t)
    BlendMode.SCREEN -> 1 - (1 - b) * (1 - t)
    BlendMode.MULTIPLY -> b * t
    BlendMode.OVERLAY -> if (b < .5f) 2 * b * t else 1 - 2 * (1 - b) * (1 - t)
    BlendMode.ADD -> min(1f, b + t)
    BlendMode.SUBTRACT -> max(0f, b - t)
}

internal fun drawLayer(canvas: Image, layer: Layer, assets: Assets): Image {
    val opacity = layer.opacity.unit0()
    val width = layer.width.coerceIn(.02f, 6f) * canvas.w
    if (opacity == 0f || !layer.rotation.isFinite()) return canvas
    val raw = when (val c = layer.content) {
        is PhotoContent -> assets.photo(c.assetId, (width * 1.5f).toInt().coerceIn(64, 4096))
        is TextContent -> assets.text(c, width.toInt().coerceIn(32, 4096))
        is StickerContent -> assets.sticker(c.id)
    } ?: return canvas
    // Shrink first with area averaging, because sampling alone would alias.
    val src = if (raw.w > width * 1.4f) raw.resized(max(1, width.roundToInt()), max(1, (raw.h * width / raw.w).roundToInt())) else raw
    val k = src.w / width
    val a = -layer.rotation * PI.toFloat() / 180f
    val c = cos(a)
    val s = sin(a)
    val cx = layer.x * canvas.w
    val cy = layer.y * canvas.h
    val hw = src.w / k / 2
    val hh = src.h / k / 2
    val ex = abs(hw * c) + abs(hh * s)
    val ey = abs(hw * s) + abs(hh * c)
    val x0 = max(0, (cx - ex).toInt() - 1)
    val x1 = min(canvas.w - 1, (cx + ex).toInt() + 1)
    val y0 = max(0, (cy - ey).toInt() - 1)
    val y1 = min(canvas.h - 1, (cy + ey).toInt() + 1)
    val out = Image(canvas.w, canvas.h, canvas.px.copyOf())
    if (y1 < y0) return out
    parallelRows(y1 - y0 + 1) { row ->
        val y = y0 + row
        for (x in x0..x1) {
            val dx = x + .5f - cx
            val dy = y + .5f - cy
            val u = dx * c - dy * s
            val v = dx * s + dy * c
            // Coverage fades over the last pixel, which smooths rotated edges.
            val edge = min(hw - abs(u), hh - abs(v)) + .5f
            if (edge <= 0f) continue
            val top = src.sample((u + hw) * k - .5f, (v + hh) * k - .5f)
            if (top ushr 24 == 0) continue
            val i = y * canvas.w + x
            val base = out.px[i]
            val cover = opacity * min(1f, edge)
            if (layer.blend == BlendMode.NORMAL) { out.px[i] = over(base, top, cover); continue }
            val ba = (base ushr 24) / 255f
            fun ch(shift: Int): Int {
                val b = ((base shr shift) and 255) / 255f
                val t = ((top shr shift) and 255) / 255f
                return to8(mix(t, blend(layer.blend, b, t), ba))
            }
            out.px[i] = over(base, argb(top ushr 24, ch(16), ch(8), ch(0)), cover)
        }
    }
    return out
}

/** Subject mask at full detail: the rough mask follows the photo's own edges (fast guided filter), then strokes. */
internal class SubjectMask(private val img: Image, op: Background) {
    private val a: Plane?
    private val b: Plane?
    private val add: Plane?
    private val sub: Plane?

    init {
        val rough = op.mask?.toPlane()
        if (rough != null) {
            val s = img.fittedTo(512)
            val guide = s.lumaPlane()
            val m = Plane(s.w, s.h).also { p ->
                for (y in 0 until s.h) for (x in 0 until s.w) p.v[y * s.w + x] = rough.at(x, y, s.w, s.h)
            }
            val r = max(2f, s.maxSide * .008f)
            fun times(p: Plane, q: Plane) = Plane(p.w, p.h, FloatArray(p.v.size) { p.v[it] * q.v[it] })
            val mi = guide.blurred(r)
            val mp = m.blurred(r)
            val mip = times(guide, m).blurred(r)
            val mii = times(guide, guide).blurred(r)
            val pa = Plane(s.w, s.h)
            val pb = Plane(s.w, s.h)
            for (i in pa.v.indices) {
                pa.v[i] = (mip.v[i] - mi.v[i] * mp.v[i]) / (mii.v[i] - mi.v[i] * mi.v[i] + 1e-3f)
                pb.v[i] = mp.v[i] - pa.v[i] * mi.v[i]
            }
            a = pa.blurred(r)
            b = pb.blurred(r)
        } else {
            a = null
            b = null
        }
        // Applied in order, so that a later stroke wins over an earlier one.
        if (op.strokes.isNotEmpty()) {
            add = strokeMask(op.strokes, img.w, img.h)
            sub = strokeMask(op.strokes.map { it.copy(erase = !it.erase) }, img.w, img.h)
        } else {
            add = null
            sub = null
        }
    }

    fun at(c: FloatArray, x: Int, y: Int): Float {
        var m = 0f
        if (a != null && b != null) {
            m = smoothstep(.15f, .85f, a.at(x, y, img.w, img.h) * luma(c[0], c[1], c[2]) + b.at(x, y, img.w, img.h))
        }
        if (sub != null) m *= 1 - sub.at(x, y, img.w, img.h)
        if (add != null) m = max(m, add.at(x, y, img.w, img.h))
        return m
    }
}

internal fun background(img: Image, op: Background, assets: Assets): Image {
    if (op.mask == null && op.strokes.isEmpty()) return img
    val mask = SubjectMask(img, op)
    if (op.mode == BackgroundMode.TRANSPARENT) {
        val out = Image(img.w, img.h)
        parallelStrips(img.h) { y0, y1 ->
            val c = FloatArray(3)
            for (y in y0 until y1) for (x in 0 until img.w) {
                val p = img.px[y * img.w + x]
                for (i in 0..2) c[i] = ((p shr (16 - 8 * i)) and 255) / 255f
                val a = ((p ushr 24) * mask.at(c, x, y) + .5f).toInt()
                out.px[y * img.w + x] = (a shl 24) or (p and 0xFFFFFF)
            }
        }
        return out
    }
    val soft = if (op.mode == BackgroundMode.BLUR) img.softRgb(.004f + .03f * op.amount.unit0()) else null
    val photo = if (op.mode == BackgroundMode.PHOTO) {
        op.assetId?.let { assets.photo(it, img.maxSide) }?.let { cover(it, img.w, img.h) } ?: return img
    } else null
    return img.mapRgb { c, x, y ->
        val m = mask.at(c, x, y)
        if (m < 1f) {
            val l = luma(c[0], c[1], c[2])
            for (i in 0..2) {
                val s = 16 - 8 * i
                val bg = when {
                    soft != null -> soft[i].at(x, y, img.w, img.h)
                    photo != null -> ((photo.px[y * img.w + x] shr s) and 255) / 255f
                    op.mode == BackgroundMode.GRAY -> l
                    else -> ((op.color shr s) and 255) / 255f
                }
                c[i] = mix(bg, c[i], m)
            }
        }
    }
}

/** Places for photos in a collage, as fractions of the canvas. */
data class Cell(val x: Float, val y: Float, val w: Float, val h: Float)

data class CollageTemplate(val name: String, val cells: List<Cell>)

private fun grid(cols: Int, rows: Int) = List(cols * rows) { Cell((it % cols) / cols.toFloat(), (it / cols) / rows.toFloat(), 1f / cols, 1f / rows) }

val collageTemplates = listOf(
    CollageTemplate("Side by side", grid(2, 1)),
    CollageTemplate("Stacked", grid(1, 2)),
    CollageTemplate("Three columns", grid(3, 1)),
    CollageTemplate("Three rows", grid(1, 3)),
    CollageTemplate("Big left", listOf(Cell(0f, 0f, .62f, 1f), Cell(.62f, 0f, .38f, .5f), Cell(.62f, .5f, .38f, .5f))),
    CollageTemplate("Big top", listOf(Cell(0f, 0f, 1f, .62f), Cell(0f, .62f, .5f, .38f), Cell(.5f, .62f, .5f, .38f))),
    CollageTemplate("Four grid", grid(2, 2)),
    CollageTemplate("Hero and three", listOf(Cell(0f, 0f, 1f, .64f)) + List(3) { Cell(it / 3f, .64f, 1f / 3, .36f) }),
    CollageTemplate("Pinwheel", listOf(Cell(0f, 0f, .6f, .4f), Cell(.6f, 0f, .4f, .6f), Cell(.4f, .6f, .6f, .4f), Cell(0f, .4f, .4f, .6f), Cell(.4f, .4f, .2f, .2f))),
    CollageTemplate("Six grid", grid(2, 3)),
    CollageTemplate("Nine grid", grid(3, 3)),
)

data class SizeTemplate(val name: String, val w: Int, val h: Int) {
    val ratio get() = w.toFloat() / h
}

val sizeTemplates = listOf(
    SizeTemplate("WhatsApp status", 1080, 1920),
    SizeTemplate("Instagram post", 1080, 1350),
    SizeTemplate("Instagram square", 1080, 1080),
    SizeTemplate("Instagram story", 1080, 1920),
    SizeTemplate("TikTok", 1080, 1920),
    SizeTemplate("Profile picture", 1080, 1080),
    SizeTemplate("Landscape", 1920, 1080),
)

data class CellView(val zoom: Float = 1f, val panX: Float = 0f, val panY: Float = 0f)

data class Collage(
    val template: CollageTemplate, val size: SizeTemplate, val gap: Float = 20f, val corner: Float = 0f,
    val color: Int = -1, val views: List<CellView> = emptyList(),
)

data class PxRect(val left: Int, val top: Int, val w: Int, val h: Int)

fun Collage.cellRects(w: Int, h: Int): List<PxRect> {
    val g = gap.unit0() * .06f * min(w, h)
    return template.cells.map {
        // A full gap at the canvas edge and one gap between neighbours.
        val l = (g / 2 + it.x * (w - g) + g / 2).roundToInt()
        val t = (g / 2 + it.y * (h - g) + g / 2).roundToInt()
        val r = (g / 2 + (it.x + it.w) * (w - g) - g / 2).roundToInt()
        val b = (g / 2 + (it.y + it.h) * (h - g) - g / 2).roundToInt()
        PxRect(l, t, max(1, r - l), max(1, b - t))
    }
}

/** Draws the collage at the given width. A cell without a photo is left as a grey tile. */
fun renderCollage(spec: Collage, photos: List<Image?>, width: Int): Image {
    val h = max(1, (width / spec.size.ratio).roundToInt())
    val out = Image(width, h).also { it.px.fill(spec.color or 0xFF000000.toInt()) }
    spec.cellRects(width, h).forEachIndexed { i, r ->
        val v = spec.views.getOrElse(i) { CellView() }
        val tile = photos.getOrNull(i)?.let { cover(it, r.w, r.h, v.zoom, v.panX, v.panY) }
            ?: Image(r.w, r.h).also { it.px.fill(0xFFB8BCC4.toInt()) }
        out.paste(tile, r.left, r.top, spec.corner.unit0() * .3f * min(r.w, r.h))
    }
    return out
}
