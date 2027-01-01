package com.bismarkkoima.nubia.core

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A made-up landscape: sky, sun, hills and a round "subject", so results can be checked by eye. */
fun scene(w: Int = 960, h: Int = 640) = Image(w, h).also { img ->
    parallelRows(h) { y ->
        for (x in 0 until w) {
            val u = x.toFloat() / w
            val v = y.toFloat() / h
            var r = mix(.25f, .95f, v * 1.4f); var g = mix(.45f, .8f, v * 1.4f); var b = mix(.8f, .7f, v)
            if (hypot((u - .75f) * 1.5f, v - .25f) < .08f) { r = 1f; g = .95f; b = .8f }
            if (v > .6f + .08f * sin(u * 9)) { val n = noise(u * 80, v * 80, 3) * .25f; r = .15f + n; g = .3f + n; b = .12f + n * .5f }
            if (hypot((u - .35f) * 1.5f, v - .55f) < .2f) { r = .8f - v * .4f; g = .25f; b = .2f + u * .3f }
            img.px[y * w + x] = argb(255, to8(r), to8(g), to8(b))
        }
    }
}

fun Image.red(x: Int, y: Int) = (px[y * w + x] shr 16) and 255
fun solid(w: Int, h: Int, c: Int) = Image(w, h).also { it.px.fill(c) }
fun Image.meanLuma() = lumaPlane().v.average()

private val stroke = Stroke(listOf(.2f, .2f, .3f, .3f), .05f)
private val circleMask = MaskData.of(Plane(96, 64).also { p ->
    for (y in 0 until 64) for (x in 0 until 96) p.v[y * 96 + x] = if (hypot((x / 96f - .35f) * 1.5f, y / 64f - .55f) < .2f) 1f else 0f
})

object TestAssets : Assets {
    override fun photo(id: String, side: Int) = if (id == "photo") solid(300, 200, argb(255, 20, 60, 200)) else null
    override fun text(content: TextContent, width: Int) = solid(width, width / 4, content.color)
    override fun sticker(id: String) = if (id == "heart") solid(120, 90, argb(255, 230, 40, 90)) else null
    override fun lut(id: String) = Lut3D.parse(cube { r, g, b -> Triple(b, g, r) })
}

fun cube(n: Int = 5, f: (Float, Float, Float) -> Triple<Float, Float, Float>) = buildString {
    append("# test\nTITLE \"t\"\nLUT_3D_SIZE $n\n")
    for (b in 0 until n) for (g in 0 until n) for (r in 0 until n) { val (x, y, z) = f(r / (n - 1f), g / (n - 1f), b / (n - 1f)); append("$x $y $z\n") }
}

val sampleOps: List<EditOp> = listOf(
    Tune(20f, 20f, 20f, 40f, -40f, 40f, 20f), Details(60f, 40f),
    Curves(rgb = listOf(CurvePoint(0f, 0f), CurvePoint(.3f, .2f), CurvePoint(.7f, .85f), CurvePoint(1f, 1f))),
    WhiteBalance(40f, -10f), Crop(.1f, .1f, .8f, .9f), Rotate(1, true, false, 8f), Perspective(50f, -30f),
    Selective(listOf(ControlPoint(.75f, .1f, 40f, -50f, 20f, 60f))), Brush(BrushEffect.EXPOSURE, 80f, listOf(stroke)),
    Heal(listOf(Stroke(listOf(.75f, .25f), .08f))), Hdr(80f), Glow(60f), TonalContrast(60f, 60f, 60f), Film(3), Vintage(0), Retro(),
    Grunge(), BlackWhite(BwFilter.RED, 0f, 50f, 40f, 50f), Vignette(), LensBlur(.35f, .55f), LensBlur(linear = true, angle = 20f),
    Frame(FrameStyle.INSTANT), Frame(FrameStyle.DOUBLE), Frame(FrameStyle.ROUNDED), FitCanvas(1f), FitCanvas(.5625f, CanvasFill.COLOR, 0xFF224466.toInt()),
    Layers(listOf(
        Layer(PhotoContent("photo"), .3f, .3f, .4f, 20f, 80f, BlendMode.SCREEN),
        Layer(TextContent("hi", argb(255, 255, 220, 0)), .6f, .7f, .3f, -15f),
        Layer(StickerContent("heart"), .8f, .2f, .2f, 10f), Layer(StickerContent("missing")),
    )),
    ColorPop(listOf(NamedColor.RED.pick()), strokes = listOf(stroke)), ColorPop(listOf(NamedColor.GREEN.pick()), shift = 40f, fade = 0f),
    ColorPop(listOf(NamedColor.BLUE.pick()), showMask = true),
    ColorMix(List(8) { Band(if (it == 0) 100f else 0f, if (it == 5) 80f else 0f, if (it == 3) 60f else 0f) }),
    ColorGrade(shadowAmount = 60f, highAmount = 60f), Dehaze(70f), Portrait(80f, 40f), Lut("swap", 80f),
    Digital(DigitalStyle.PIXELS), Digital(DigitalStyle.SIXTEEN), Digital(DigitalStyle.ONE_BIT), Digital(DigitalStyle.HANDHELD),
    Digital(DigitalStyle.JPEG, size = 60f), Digital(DigitalStyle.SCREEN, size = 80f), Digital(DigitalStyle.GLITCH),
    Pattern(PatternStyle.HEARTS, opacity = 70f), Pattern(PatternStyle.BRICKS), Pattern(PatternStyle.STARS), Pattern(PatternStyle.WAVES),
    Frame(FrameStyle.STAMP), Frame(FrameStyle.WINDOW),
    Background(circleMask, mode = BackgroundMode.BLUR), Background(circleMask, mode = BackgroundMode.GRAY),
    Background(circleMask, mode = BackgroundMode.PHOTO, assetId = "photo"), Background(circleMask, mode = BackgroundMode.TRANSPARENT),
    curvePresets[7].curves, curvePresets[2].curves.copy(strokes = listOf(stroke.copy(size = .2f))),
    Bloom(80f), Halation(90f), Fringe(80f), Fringe(60f, true, 30f), Denoise(), Erase(listOf(Stroke(listOf(.35f, .5f, .35f, .6f), .17f))),
    Expand(), Expand(0f, 60f, 0f, 0f, ExpandFill.MIRROR), HeadPose(80f, 40f, 30f, 30f, .35f, .55f),
) + flashGrades.indices.map { Flash(it) }

class EngineTest {
    private val r = Renderer(TestAssets)

    @Test fun `no step changes its input`() {
        val s = scene(240, 160)
        val before = s.px.copyOf()
        for (op in sampleOps) { r.apply(s, op); assertContentEquals(before, s.px, op.title) }
    }

    @Test fun `every kind of step is sampled and changes the picture`() {
        assertEquals(40, sampleOps.map { it::class }.toSet().size)
        val s = scene(240, 160)
        for (op in sampleOps) { val o = r.apply(s, op); assertTrue(o.w != s.w || o.h != s.h || !o.px.contentEquals(s.px), op.title) }
    }

    @Test fun `neutral settings leave the picture alone`() {
        val s = scene(240, 160)
        val neutral = listOf(
            Tune(), Details(), Curves(), WhiteBalance(), Crop(), Rotate(), Perspective(), Selective(), Brush(), Heal(), Hdr(0f, 0f, 0f),
            Glow(0f), TonalContrast(0f, 0f, 0f), Film(0, 0f, 0f), Vintage(0, 0f, 0f), Retro(0, 0f, 0f, 0f), Grunge(0, 0f, 0f),
            ColorPop(), ColorPop(listOf(NamedColor.RED.pick()), fade = 0f), ColorMix(), ColorGrade(), Dehaze(0f), Portrait(0f, 0f), Digital(amount = 0f),
            Pattern(opacity = 0f), Lut("swap", 0f), Vignette(outer = 0f), LensBlur(blur = 0f), Layers(), Background(),
            Bloom(0f), Halation(0f), Fringe(0f), Denoise(0f, 0f), Flash(0, 0f, 0f, 0f, 0f), Erase(), Expand(0f, 0f, 0f, 0f), HeadPose(),
        )
        for (op in neutral) {
            val o = r.apply(s, op)
            assertTrue(s.px.indices.all { i -> (0..2).all { abs(((s.px[i] shr 8 * it) and 255) - ((o.px[i] shr 8 * it) and 255)) <= 1 } }, op.title)
        }
    }

    @Test fun `sliders go the right way`() {
        val s = scene(240, 160)
        assertTrue(r.apply(s, Tune(brightness = 50f)).meanLuma() > s.meanLuma() + .05)
        assertTrue(r.apply(s, Tune(brightness = -50f)).meanLuma() < s.meanLuma() - .05)
        val dark = solid(64, 64, argb(255, 50, 50, 50))
        val light = solid(64, 64, argb(255, 215, 215, 215))
        assertTrue(r.apply(dark, Tune(shadows = 80f)).red(9, 9) > 60)
        assertTrue(r.apply(light, Tune(highlights = -80f)).red(9, 9) < 200)
        val grey = solid(8, 8, argb(255, 128, 128, 128))
        val p = r.apply(grey, WhiteBalance(50f)).px[0]
        assertTrue(((p shr 16) and 255) > (p and 255) + 20)
    }

    @Test fun `quarter turns and flips are exact`() {
        val s = scene(30, 20)
        assertContentEquals(s.px, r.render(s, List(4) { Rotate(1) }).px)
        assertContentEquals(r.apply(s, Rotate(2)).px, r.apply(s, Rotate(0, true, true)).px)
        val t = r.apply(s, Rotate(1))
        assertEquals(20 to 30, t.w to t.h)
        assertEquals(s.px[0], t.px[t.w - 1]) // Clockwise: the top left goes to the top right.
    }

    @Test fun `straightening leaves no empty corners`() {
        // A clamped sample outside the photo would repeat the bright border.
        val s = solid(200, 120, argb(255, 10, 10, 10))
        val o = r.apply(s, Rotate(angle = 17f))
        assertTrue(o.w < s.w && abs(o.w.toFloat() / o.h - 200f / 120) < .05)
        for (deg in 1..45) {
            val k = straightenScale(200, 120, deg.toFloat())
            val a = Math.toRadians(deg.toDouble())
            val hw = 100 * k; val hh = 60 * k
            assertTrue(hw * Math.cos(a) + hh * Math.sin(a) <= 100.01 && hw * Math.sin(a) + hh * Math.cos(a) <= 60.01)
        }
    }

    @Test fun `healing removes a spot`() {
        val s = Image(400, 300).also { for (i in it.px.indices) { val v = 120 + (i % 400) / 10; it.px[i] = argb(255, v, v, v) } }
        for (y in 140..152) for (x in 200..212) s.px[y * 400 + x] = argb(255, 10, 10, 10)
        val o = r.apply(s, Heal(listOf(Stroke(listOf(206f / 400, 146f / 300), .05f))))
        for (y in 135..157) for (x in 195..217) assertTrue(abs(o.red(x, y) - (120 + x / 10)) < 8, "spot left at $x,$y: ${o.red(x, y)}")
        assertEquals(s.px[0], o.px[0])
    }

    private fun Image.rgb(x: Int, y: Int) = px[y * w + x].let { Triple((it shr 16) and 255, (it shr 8) and 255, it and 255) }

    @Test fun `erasing takes out a large object and leaves the rest`() {
        val s = scene(960, 640)
        val clean = Image(960, 640).also { o -> s.px.copyInto(o.px) }
        // A bright block, standing partly on the hills and partly in the sky.
        for (y in 330..520) for (x in 600..720) s.px[y * 960 + x] = argb(255, 250, 20, 240)
        val o = r.apply(s, Erase(listOf(Stroke(listOf(660f / 960, 350f / 640, 660f / 960, 500f / 640), .1f))))
        var left = 0
        for (y in 300..550) for (x in 570..750) {
            val (a, g, b) = o.rgb(x, y)
            if (a - g > 60 && b - g > 60) left++
        }
        assertEquals(0, left)
        var d = 0L
        for (y in 330..520) for (x in 600..720) d += abs(o.rgb(x, y).second - clean.rgb(x, y).second)
        assertTrue(d / (190.0 * 120) < 30, "the fill is ${d / (190.0 * 120)} away from what was there")
        assertEquals(s.px[0], o.px[0])
        assertEquals(s.px[639 * 960 + 959], o.px[639 * 960 + 959])
        // With everything painted there is nothing to copy.
        assertContentEquals(s.px, r.apply(s, Erase(listOf(Stroke(listOf(.5f, .5f), 1f)))).px)
        assertEquals(6, r.apply(solid(6, 6, -1), Erase(listOf(stroke))).w)
    }

    @Test fun `expanding keeps the photo and carries it on`() {
        val s = scene(480, 320)
        for (f in ExpandFill.entries) {
            val o = r.apply(s, Expand(50f, 0f, 20f, 0f, f, argb(255, 1, 2, 3)))
            assertEquals(600 to 352, o.w to o.h)
            assertEquals(s.px[200 * 480 + 240], o.px[232 * 600 + 360])
        }
        assertEquals(argb(255, 1, 2, 3), r.apply(s, Expand(fill = ExpandFill.COLOR, color = argb(255, 1, 2, 3))).px[0])
        val o = r.apply(s, Expand(50f, 0f, 0f, 0f))
        val sky = o.rgb(40, 20)
        val ground = o.rgb(40, 300)
        assertTrue(sky.third > sky.first && ground.second > ground.third, "sky $sky, ground $ground")
    }

    @Test fun `denoise clears noise and keeps an edge`() {
        val rnd = kotlin.random.Random(2)
        val s = Image(400, 200).also { for (i in it.px.indices) {
            fun n(v: Int) = v + rnd.nextInt(-14, 15)
            val v = if (i % 400 < 200) 70 else 180; it.px[i] = argb(255, n(v), n(v), n(v)) } }
        val o = r.apply(s, Denoise(70f, 80f, 0f))
        fun rough(i: Image): Double { var d = 0.0; for (y in 20..180) for (x in 20..150) d += abs(i.rgb(x, y).second - 70); return d / (161 * 131) }
        assertTrue(rough(o) < rough(s) * .4, "${rough(s)} to ${rough(o)}")
        assertTrue(o.red(203, 100) - o.red(196, 100) > 85)
    }

    @Test fun `light effects stay near the light and have the right colour`() {
        val s = solid(600, 400, argb(255, 20, 20, 20))
        for (y in 180..220) for (x in 280..320) s.px[y * 600 + x] = -1
        val h = r.apply(s, Halation(100f)).rgb(326, 200)
        assertTrue(h.first > h.second + 30 && h.second >= h.third, "$h")
        val b = r.apply(s, Bloom(100f, warmth = 0f))
        assertTrue(b.red(330, 200) > 45 && b.red(330, 200) > b.red(400, 200), "${b.red(330, 200)} ${b.red(400, 200)}")
        assertTrue(b.red(5, 5) < 26)
        val f = r.apply(s, Fringe(100f, true))
        assertTrue(f.rgb(322, 200).first > 200 && f.rgb(322, 200).third < 60, "red is pushed right")
    }

    @Test fun `flash lights the middle and darkens the surroundings`() {
        val s = solid(300, 400, argb(255, 140, 110, 95))
        val o = r.apply(s, Flash())
        assertTrue(o.red(150, 168) > 165 && o.red(5, 395) < 110, "${o.red(150, 168)} ${o.red(5, 395)}")
        assertTrue(o.red(150, 168) < 250, "skin keeps its tone")
    }

    @Test fun `head pose moves the face one way and nothing outside it`() {
        val s = Image(400, 400).also { for (i in it.px.indices) it.px[i] = argb(255, i % 400 * 255 / 400, 0, 0) }
        for (t in listOf(-100f, 100f)) for (k in listOf(-100f, 100f)) {
            val o = r.apply(s, HeadPose(turn = t, tilt = k * 0, x = .5f, y = .5f))
            assertEquals(s.px[3], o.px[3])
            val row = (0 until 400).map { o.red(it, 200) }
            assertTrue(row.zipWithNext().all { (a, b) -> b >= a }, "the picture folds over itself")
            assertTrue((row[200] - s.red(200, 200)) * t < 0)
        }
    }

    @Test fun `curve presets differ, never run backwards, and can be masked`() {
        assertEquals(curvePresets.size, curvePresets.map { it.name }.toSet().size)
        assertEquals(curvePresets.size, curvePresets.map { it.curves }.toSet().size)
        for (p in curvePresets) for (c in listOf(p.curves.rgb, p.curves.red, p.curves.green, p.curves.blue))
            assertTrue(curveLut(c).toList().zipWithNext().all { (a, b) -> b >= a - 1e-4f }, p.name)
        val s = solid(200, 100, argb(255, 90, 90, 90))
        val at = Stroke(listOf(.25f, .5f), .1f)
        val c = curvePresets[3].curves
        val only = r.apply(s, c.copy(strokes = listOf(at)))
        assertTrue(only.red(50, 50) > 100 && only.red(150, 50) == 90)
        val but = r.apply(s, c.copy(strokes = listOf(at.copy(erase = true))))
        assertTrue(but.red(50, 50) == 90 && but.red(150, 50) > 100)
        assertTrue((PresetCodec.fromEdit("x", listOf(c.copy(strokes = listOf(at))))!!.ops[0] as Curves).strokes.isEmpty())
        val h = histogram(s)
        assertEquals(1f, h[0][90])
        assertTrue(h.all { a -> a.all { it in 0f..1f } } && h[1][200] == 0f)
    }

    @Test fun `cut out keeps the subject and later strokes win`() {
        val s = scene(240, 160)
        val o = r.apply(s, Background(circleMask, mode = BackgroundMode.TRANSPARENT))
        assertEquals(255, o.px[88 * 240 + 84] ushr 24)
        assertEquals(0, o.px[10 * 240 + 200] ushr 24)
        val at = listOf(.8f, .2f)
        fun alpha(vararg erase: Boolean) = r.apply(s, Background(circleMask, erase.map { Stroke(at, .1f, it) }, BackgroundMode.TRANSPARENT)).px[32 * 240 + 192] ushr 24
        assertEquals(255, alpha(false))
        assertEquals(0, alpha(false, true))
        assertEquals(255, alpha(false, true, false))
        val png = r.apply(o, Tune(brightness = 20f))
        assertEquals(0, png.px[10 * 240 + 200] ushr 24)
    }

    @Test fun `layers respect opacity and blend mode`() {
        val s = solid(100, 100, argb(255, 100, 100, 100))
        fun mid(op: Float, m: BlendMode) = r.apply(s, Layers(listOf(Layer(TextContent("x", argb(255, 200, 200, 200)), width = .5f, opacity = op, blend = m)))).red(50, 50)
        assertEquals(200, mid(100f, BlendMode.NORMAL))
        assertEquals(150, mid(50f, BlendMode.NORMAL))
        assertEquals(100, mid(100f, BlendMode.DARKEN))
        assertEquals(78, mid(100f, BlendMode.MULTIPLY))
        assertEquals(255, mid(100f, BlendMode.ADD))
        assertEquals(100, mid(0f, BlendMode.NORMAL))
    }

    @Test fun `presets survive a file and a code`() {
        val all = PresetCodec.fromEdit("Mine", sampleOps)!!
        assertTrue(all.ops.none { it is Crop || it is Heal || it is Background || it is Layers || it is Lut })
        assertTrue(all.ops.none { it is ColorPop && it.strokes.isNotEmpty() })
        assertEquals(all, PresetCodec.parse(PresetCodec.toJson(all)))
        assertEquals(all, PresetCodec.parse(PresetCodec.toCode(all)))
        for (l in builtInLooks) assertEquals(l, PresetCodec.parse(PresetCodec.toCode(l)))
        assertNull(PresetCodec.fromEdit("x", listOf(Crop())))
    }

    @Test fun `bad presets are refused or made safe`() {
        for (t in listOf("", "hello", "NUBIA1:", "NUBIA1:!!!", "{}", """{"name":"x","ops":[]}""", """{"name":"x","ops":[{"type":"crop"}]}""", "{\"name\":\"" + "a".repeat(70000) + "\",\"ops\":[{\"type\":\"tune\"}]}"))
            assertNull(PresetCodec.parse(t), t.take(40))
        val wild = PresetCodec.parse("""{"name":"x","ops":[{"type":"tune","brightness":1e30},{"type":"film","style":-7,"grain":-1e9},{"type":"fit","ratio":1e-20,"margin":1e9},{"type":"frame","width":1e20},{"type":"lensblur","x":1e30,"angle":1e30},{"type":"curves","rgb":[{"x":5,"y":-5}]}]}""")
        assertNotNull(wild)
        val o = r.render(scene(60, 40), wild.ops)
        assertTrue(o.w < 1000 && o.h < 1000, "${o.w}x${o.h}")
    }

    @Test fun `edits survive saving`() {
        val s = kotlinx.serialization.builtins.ListSerializer(EditOp.serializer())
        assertEquals(sampleOps, PresetCodec.json.decodeFromString(s, PresetCodec.json.encodeToString(s, sampleOps)))
    }

    @Test fun `collages fill their canvas`() {
        for (t in collageTemplates) {
            assertEquals(1f, t.cells.map { it.w * it.h }.sum(), .001f, t.name)
            val c = Collage(t, sizeTemplates[1], gap = 30f)
            val rects = c.cellRects(540, 675)
            assertTrue(rects.all { it.left >= 0 && it.top >= 0 && it.left + it.w <= 540 && it.top + it.h <= 675 }, t.name)
            for (i in rects.indices) for (j in 0 until i) {
                val a = rects[i]; val b = rects[j]
                assertTrue(a.left + a.w <= b.left || b.left + b.w <= a.left || a.top + a.h <= b.top || b.top + b.h <= a.top, "${t.name} overlaps")
            }
        }
        val o = renderCollage(Collage(collageTemplates[6], sizeTemplates[2], gap = 0f), List(4) { solid(50, 80, argb(255, 60 * it, 0, 0)) }, 200)
        assertEquals(listOf(0, 60, 120, 180), listOf(o.red(20, 20), o.red(180, 20), o.red(20, 180), o.red(180, 180)))
    }

    @Test fun `crop box stays inside the photo and keeps its shape`() {
        val rnd = kotlin.random.Random(4)
        repeat(3000) {
            val ratio = if (it % 2 == 0) null else .3f + rnd.nextFloat() * 3
            var c = if (ratio == null) Crop(.2f, .2f, .7f, .8f) else centredCrop(ratio)
            repeat(4) { c = c.dragged(rnd.nextInt(-1, 2), rnd.nextInt(-1, 2), rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1, ratio) }
            assertTrue(c.left >= 0 && c.top >= 0 && c.right <= 1 && c.bottom <= 1 && c.right > c.left && c.bottom > c.top, "$c")
            if (ratio != null) assertEquals(1f, (c.right - c.left) / (c.bottom - c.top) / ratio, .02f, "$c $ratio")
        }
    }

    private fun chroma(p: Int): Float { val t = FloatArray(3); oklab(p, t); return hypot(t[1], t[2]) }

    @Test fun `each named colour is kept and the other seven turn grey`() {
        // Light, normal and dark versions of all eight, in tiles of 40 pixels.
        val shades = listOf(1f, .8f, .55f)
        val s = Image(320, 120)
        for (y in 0 until 120) for (x in 0 until 320) {
            val c = NamedColor.entries[x / 40].swatch
            val k = shades[y / 40]
            s.px[y * 320 + x] = argb(255, (((c shr 16) and 255) * k).toInt(), (((c shr 8) and 255) * k).toInt(), ((c and 255) * k).toInt())
        }
        for (n in NamedColor.entries) {
            val o = r.apply(s, ColorPop(listOf(n.pick())))
            for (m in NamedColor.entries) for (row in 0..2) {
                val i = (row * 40 + 20) * 320 + m.ordinal * 40 + 20
                val kept = chroma(o.px[i]) / chroma(s.px[i])
                if (m == n) assertTrue(kept > .93f, "$n shade $row lost its colour: $kept") else assertTrue(kept < .12f, "$n let $m through at shade $row: $kept")
            }
        }
    }

    @Test fun `colour pop has clean edges and no speckles in noise`() {
        val rnd = kotlin.random.Random(1)
        // A noisy yellow half beside a noisy grey-blue half, as in a photo taken in poor light.
        val s = Image(600, 400).also { for (i in it.px.indices) {
            fun n(v: Int) = (v + rnd.nextInt(-22, 23)).coerceIn(0, 255)
            it.px[i] = if (i % 600 < 300) argb(255, n(205), n(170), n(50)) else argb(255, n(105), n(115), n(135))
        } }
        val m = r.apply(s, ColorPop(listOf(NamedColor.YELLOW.pick()), showMask = true))
        var bad = 0
        for (y in 0 until 400) for (x in 0 until 600) if (abs(x - 300) > 3) { val v = m.red(x, y); if (if (x < 300) v < 200 else v > 50) bad++ }
        assertTrue(bad < 600 * 400 / 500, "$bad speckles")
    }

    @Test fun `picking, inverting and recolouring`() {
        val s = Image(200, 100).also { for (i in it.px.indices) it.px[i] = if (i % 200 < 100) argb(255, 220, 50, 40) else argb(255, 40, 90, 220) }
        val red = pickColor(s, .2f, .5f)!!
        assertTrue(hueGap(red.hue, NamedColor.RED.hue) < 12)
        assertNull(pickColor(solid(50, 50, argb(255, 120, 121, 122)), .5f, .5f))
        val kept = r.apply(s, ColorPop(listOf(red)))
        val inv = r.apply(s, ColorPop(listOf(red), invert = true))
        assertTrue(chroma(kept.px[50 * 200 + 40]) > .1f && chroma(kept.px[50 * 200 + 160]) < .01f)
        assertTrue(chroma(inv.px[50 * 200 + 40]) < .01f && chroma(inv.px[50 * 200 + 160]) > .1f)
        val p = r.apply(s, ColorPop(listOf(red), shift = 64f, fade = 0f)).px[50 * 200 + 40]
        assertTrue(((p shr 8) and 255) > ((p shr 16) and 255), "red becomes green")
    }

    @Test fun `mixer changes only its own colour`() {
        val s = Image(200, 100).also { for (i in it.px.indices) it.px[i] = if (i % 200 < 100) argb(255, 220, 50, 40) else argb(255, 40, 90, 220) }
        val o = r.apply(s, ColorMix(List(8) { Band(saturation = if (it == NamedColor.BLUE.ordinal) -100f else 0f) }))
        assertTrue(chroma(o.px[5150]) < .02f)
        assertTrue(abs(chroma(o.px[5050]) - chroma(s.px[5050])) < .01f)
    }

    @Test fun `lut files`() {
        assertNotNull(Lut3D.parse(cube { r, g, b -> Triple(r, g, b) }))
        val p = r.apply(solid(4, 4, argb(255, 200, 100, 30)), Lut("swap", 100f)).px[0]
        assertEquals(argb(255, 30, 100, 200), p)
        for (bad in listOf("", "hello", "LUT_3D_SIZE 2\n0 0 0", "LUT_3D_SIZE 9999", "LUT_1D_SIZE 4\n0 0 0", "LUT_3D_SIZE 2\n" + "0 x 0\n".repeat(8), "0 0 0"))
            assertNull(Lut3D.parse(bad), bad.take(30))
    }

    @Test fun `dehaze adds contrast to a hazy photo`() {
        val clear = scene(240, 160)
        val hazy = clear.mapRgb { c, _, _ -> for (i in 0..2) c[i] = c[i] * .45f + .88f * .55f }
        fun spread(i: Image): Double {
            val v = i.lumaPlane().v
            val m = v.average()
            return v.sumOf { (it - m) * (it - m) } / v.size
        }
        assertTrue(spread(r.apply(hazy, Dehaze(80f))) > spread(hazy) * 1.5)
    }

    @Test fun `auto fixes help`() {
        val dull = solid(100, 100, 0).also { for (i in it.px.indices) { val v = 60 + (i % 100) / 2; it.px[i] = argb(255, v, v, v) } }
        val t = autoTune(dull)
        assertTrue(t.brightness > 0 && t.contrast > 0)
        val blue = solid(50, 50, argb(255, 100, 120, 160))
        val p = r.apply(blue, autoWhiteBalance(blue)).px[0]
        assertTrue(abs(((p shr 16) and 255) - (p and 255)) < 15)
    }
}

class PreviewExportTest {
    private val r = Renderer(TestAssets)

    @Test fun `preview matches a larger export`() {
        val big = scene(1920, 1280)
        val small = big.resized(960, 640)
        val limit = 9.0
        for (op in sampleOps) {
            var a = r.apply(small, op)
            var b = r.apply(big, op).resized(a.w, a.h)
            // Hard block edges may land one pixel apart, so blocks are compared as seen from a little further off.
            if (op is Digital) { a = a.resized(a.w / 6, a.h / 6); b = b.resized(a.w, a.h) }
            var d = 0L
            // Colour under a transparent pixel cannot be seen, so weight colour by alpha.
            fun seen(p: Int, shift: Int) = ((p shr shift) and 255) * (p ushr 24) / 255
            for (i in a.px.indices) for (s in 0..16 step 8) d += abs(seen(a.px[i], s) - seen(b.px[i], s))
            val mean = d.toDouble() / a.px.size / 3
            assertTrue(mean < limit, "${op.title}: preview and export differ by $mean")
            if (mean > 2) println("preview/export difference, ${op.title}: %.2f of 255".format(mean))
        }
    }
}

class ContactSheetTest {
    private val r = Renderer(TestAssets)

    @Test fun `contact sheet and timings`() {
        val s = scene(1280, 854)
        for (op in sampleOps) r.apply(s, op)
        val tw = 320
        val items = listOf<Pair<String, EditOp?>>("Original" to null) + sampleOps.map { it.title to it }
        val cols = 7
        val sheet = BufferedImage(cols * tw, ((items.size + cols - 1) / cols) * 250, BufferedImage.TYPE_INT_ARGB)
        val g = sheet.createGraphics()
        val times = StringBuilder()
        items.forEachIndexed { i, (name, op) ->
            var o = s
            val ms = measureTimeMillis { if (op != null) o = r.apply(s, op) }
            times.append("$name ${ms}ms; ")
            val k = minOf((tw - 10f) / o.w, 220f / o.h)
            val t = o.resized((o.w * k).roundToInt(), (o.h * k).roundToInt())
            val bi = BufferedImage(t.w, t.h, BufferedImage.TYPE_INT_ARGB).also { it.setRGB(0, 0, t.w, t.h, t.px, 0, t.w) }
            g.drawImage(bi, (i % cols) * tw + 5, (i / cols) * 250 + 22, null)
            g.drawString(name, (i % cols) * tw + 5, (i / cols) * 250 + 16)
        }
        println("1280x854 on ${Runtime.getRuntime().availableProcessors()} cores: $times")
        ImageIO.write(sheet, "png", File("build/contact-sheet.png").also { it.parentFile.mkdirs() })
    }
}
