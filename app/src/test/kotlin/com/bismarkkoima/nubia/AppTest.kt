package com.bismarkkoima.nubia

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.bismarkkoima.nubia.core.*
import java.io.File
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
abstract class AppTestBase {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    protected val model get() = ViewModelProvider(rule.activity)[EditorModel::class.java]

    @org.junit.Before fun decoder() {
        decodeForTest = { uri, side ->
            val b = android.graphics.BitmapFactory.decodeFile(uri.path) ?: throw java.io.IOException("Not a photo")
            b.toImage().fittedTo(side)
        }
    }

    protected fun photo(name: String, w: Int = 900, h: Int = 1100): Uri {
        val img = Image(w, h)
        for (y in 0 until h) for (x in 0 until w) {
            val v = y.toFloat() / h
            val u = x.toFloat() / w
            img.px[y * w + x] = when {
                hypot(u - .7f, (v - .25f) * 1.2f) < .09f -> argb(255, 255, 235, 190)
                v > .62f + .1f * kotlin.math.sin(u * 7) -> argb(255, 150 + (x * 7 + y * 3) % 25, 90, 50)
                else -> argb(255, (230 - 120 * (1 - v)).toInt(), (150 + 30 * v).toInt(), (200 - 90 * v).toInt())
            }
        }
        val f = File(rule.activity.cacheDir, name)
        f.outputStream().use { img.toBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(f)
    }

    protected fun settle() {
        rule.waitUntil(20_000) { model.busy == null }
        Thread.sleep(500)
        rule.waitForIdle()
    }

    protected fun shot(name: String) {
        settle()
        val f = File("build/shots/$name.png").also { it.parentFile!!.mkdirs() }
        f.outputStream().use { rule.runOnUiThread<Bitmap> { rule.activity.window.decorView.let { v -> Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(android.graphics.Canvas(it)) } } }.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    protected fun openPhoto() {
        rule.runOnUiThread { model.open(photo("a.png")) }
        settle()
        rule.waitUntil(20_000) { model.baseImage != null }
    }

    protected fun tool(name: String) {
        rule.onNodeWithText("Tools").performClick()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(name))
        rule.onNodeWithText(name).performClick()
        settle()
    }

    protected val photoView get() = rule.onNodeWithContentDescription("Your photo")
}

class LooksAndCollageTest : AppTestBase() {
    @Test fun homeLooksAndExport() {
        shot("home")
        openPhoto()
        rule.waitUntil(30_000) { model.lookThumbs.size >= builtInLooks.size }
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Golden"))
        rule.onNodeWithText("Golden").performClick()
        shot("looks")
        assertEquals(2, model.ops.size)
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Crisp"))
        rule.onNodeWithText("Crisp").performClick()
        settle()
        assertEquals("the second look replaces the first", builtInLooks.first { it.name == "Crisp" }.ops, model.ops)
        rule.onNodeWithText("Show QR").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Share picture").assertExists()
        rule.onAllNodesWithContentDescription("Close").onLast().performClick()
        rule.onNodeWithText("Export").performClick()
        shot("export")
    }

    @Test fun stampsAndLuts() {
        openPhoto()
        tool("Retro stamps")
        rule.onNodeWithText("● REC").performClick()
        shot("stamp")
        assertEquals(1, (model.active as Layers).layers.size)
        val f = File(rule.activity.cacheDir, "Warm film.cube").apply {
            writeText("LUT_3D_SIZE 2\n" + (0 until 8).joinToString("\n") { "${it % 2} ${it / 2 % 2 * .9} ${it / 4 * .7}" })
        }
        val id = model.store.importLut(Uri.fromFile(f))
        assertEquals("Warm film", id)
        assertNotNull(model.store.lut(id!!))
        assertNull(model.store.lut("../looks.json"))
        assertNull(model.store.importLut(Uri.fromFile(f.apply { writeText("nope") })))
    }

    @Test fun collage() {
        rule.runOnUiThread { model.startCollage(List(3) { photo("c$it.png", 500 + 200 * it, 600) }) }
        settle()
        rule.waitUntil(20_000) { model.collageShown != null }
        rule.onNodeWithText("Big left · 3").performClick()
        shot("collage")
        rule.onNodeWithText("Edit").performClick()
        settle()
        assertEquals(Screen.EDITOR, model.screen)
        assertNotNull(model.shown)
    }

    @Test fun filesQrAndText() {
        val store = Store(rule.activity)
        val img = store.begin(photo("s.png"))
        assertEquals(900 to 1100, img.w to img.h)
        for (p in builtInLooks) assertEquals(p.name, p, readQr(writeQr(p)!!)?.let { PresetCodec.parse(it) })
        val qr = File(rule.activity.cacheDir, "q.png")
        qr.outputStream().use { writeQr(builtInLooks[0])!!.toBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        val f = File(rule.activity.cacheDir, "p.json").apply { writeText(PresetCodec.toJson(builtInLooks[1])) }
        assertEquals(builtInLooks[1], store.importLook(Uri.fromFile(f)))
        val t = AndroidAssets(rule.activity, store).text(TextContent("Hello"), 300)!!
        assertEquals(300, t.w)
        assertTrue(t.hasTransparency() && t.px.any { it ushr 24 == 255 })
        store.saveLooks(builtInLooks)
        assertEquals(builtInLooks, store.loadLooks())
    }
}

class StickerTest : AppTestBase() {
    @Test fun everyStickerOpens() {
        val book = StickerBook(rule.activity)
        assertTrue(book.packs.size >= 20)
        val all = book.packs.flatMap { it.stickers }
        assertEquals(all.size, all.map { it.id }.toSet().size)
        for (s in all) {
            val b = book.picture(s.id)
            assertNotNull(s.id, b)
            assertTrue(s.id, maxOf(b!!.width, b.height) >= 300 && b.hasAlpha())
        }
        assertNull(book.picture("../stickers/index"))
        assertNull(book.picture("nope"))
    }

    @Test fun trayAddsAndStars() {
        openPhoto()
        tool("Stickers")
        rule.onNodeWithContentDescription("Red lipstick").performClick()
        settle()
        val before = model.shown
        rule.onNodeWithContentDescription("Next pack").performClick()
        rule.onNodeWithContentDescription("Kezia").performClick()
        settle()
        assertNotSame(before, model.shown)
        rule.onNodeWithTag("packs").performScrollToNode(hasText("Fashion dolls"))
        rule.onNodeWithText("Fashion dolls").performClick()
        rule.onNodeWithContentDescription("Zuri").performClick()
        rule.onNodeWithContentDescription("Star Zuri").performClick()
        shot("stickers")
        assertEquals(listOf("glam/red-lipstick", "fashion-dolls/kezia", "fashion-dolls/zuri"), (model.active as Layers).layers.map { (it.content as StickerContent).id })
        for (name in listOf("Glam", "Glam girls", "Gadgets", "Aero", "Scrapbook", "Toy box")) {
            rule.onNodeWithTag("packs").performScrollToNode(hasText(name))
            rule.onNodeWithText(name).performClick()
            // Pictures load in the background, several at once.
            val first = model.stickers.packs.first { it.name == name }.stickers.take(8)
            rule.waitUntil(20_000) { first.all { model.stickers.cachedThumb(it.id) != null } }
            shot("stickers-" + name.lowercase().replace(' ', '-'))
        }
        rule.onNodeWithContentDescription("Starred stickers").performClick()
        rule.onNodeWithContentDescription("Zuri").assertExists()
        settle()
        assertEquals(setOf("fashion-dolls/zuri"), model.store.loadStarred())
        rule.onNodeWithText("Done").performClick()
        rule.onNodeWithText("Zuri").assertExists()
        shot("stickers-layer")
        rule.onNodeWithContentDescription("Apply").performClick()
        settle()
        assertEquals("saved with the edit", model.ops, model.store.loadSteps())
    }
}

class EveryToolTest : AppTestBase() {
    @Test fun everyToolOpensAndApplies() {
        openPhoto()
        val names = listOf("Details", "Curves", "White balance", "Rotate", "Perspective", "Fit to size", "Background", "Layers", "Selective", "Brush",
            "Healing", "HDR", "Glow", "Tonal contrast", "Film", "Vintage", "Retro", "Grunge", "Black & white", "Noir", "Lens blur", "Vignette", "Frames",
            "Dehaze", "Colour mixer", "Colour grade", "LUTs", "Portrait", "Drama", "Digital 95", "Pixels", "JPEG crush", "Tube screen", "Glitch", "Window frame",
            "Stamp frame", "Patterns", "Bloom", "Halation", "Chromatic aberration", "Denoise", "Flash camera", "Erase", "Expand", "Head pose")
        for (n in names) {
            tool(n)
            assertNotNull(n, model.active)
            if (n in setOf("Curves", "Colour grade", "Window frame", "Digital 95", "Flash camera", "Expand", "Head pose", "Halation")) shot("tool-${n.replace(' ', '-')}")
            rule.onNodeWithContentDescription("Cancel").performClick()
            settle()
        }
    }
}

class EditingTest : AppTestBase() {
    @Test fun swipeChangesSliderAndUndoWorks() {
        openPhoto()
        tool("Tune image")
        photoView.performTouchInput { swipe(center, center + androidx.compose.ui.geometry.Offset(150f, 0f), 200) }
        assertTrue((model.active as Tune).brightness > 5f)
        shot("tune")
        rule.onNodeWithContentDescription("Apply").performClick()
        settle()
        assertEquals(1, model.ops.size)
        rule.onNodeWithContentDescription("Undo").performClick()
        assertEquals(0, model.ops.size)
        rule.onNodeWithContentDescription("Redo").performClick()
        settle()
        assertEquals(model.ops, model.store.loadSteps())
        rule.onNodeWithText("Steps: 1").performClick()
        rule.onNodeWithText("1. Tune image").performClick()
        settle()
        assertTrue(model.active is Tune)
        rule.onNodeWithContentDescription("Cancel").performClick()
        settle()
        assertEquals(1, model.ops.size)
    }

    @Test fun cropBrushHealAndSelective() {
        openPhoto()
        tool("Crop")
        rule.onNodeWithText("Square").performClick()
        shot("crop")
        photoView.performTouchInput { swipe(center, center + androidx.compose.ui.geometry.Offset(0f, 120f), 200) }
        rule.onNodeWithContentDescription("Apply").performClick()
        settle()
        assertEquals(1f, model.shown!!.width / model.shown!!.height.toFloat(), .01f)
        tool("Selective")
        photoView.performTouchInput { click(center) }
        shot("selective")
        assertEquals(1, (model.active as Selective).points.size)
        rule.onNodeWithContentDescription("Apply").performClick()
        settle()
        tool("Brush")
        photoView.performTouchInput { swipe(centerLeft + androidx.compose.ui.geometry.Offset(150f, 0f), center, 300) }
        settle()
        assertEquals(1, (model.active as Brush).strokes.size)
        rule.onNodeWithContentDescription("Cancel").performClick()
        settle()
        tool("Healing")
        photoView.performTouchInput { click(center) }
        assertEquals(1, (model.active as Heal).strokes.size)
    }

    @Test fun curvePresetsAndMask() {
        openPhoto()
        tool("Curves")
        rule.onNodeWithText("Presets").performClick()
        rule.onNodeWithTag("curve presets").performScrollToNode(hasText("Lagoon 2"))
        rule.onNodeWithText("Lagoon 2").performClick()
        shot("curve-presets")
        val lagoon = curvePresets.first { it.name == "Lagoon 2" }.curves
        assertEquals(lagoon, model.active)
        rule.onNodeWithText("Masking").performClick()
        photoView.performTouchInput { swipe(centerLeft + androidx.compose.ui.geometry.Offset(150f, 0f), center, 300) }
        shot("curve-mask")
        assertEquals(1, (model.active as Curves).strokes.size)
        rule.onNodeWithText("Presets").performClick()
        rule.onNodeWithTag("curve presets").performScrollToNode(hasText("Faded"))
        rule.onNodeWithText("Faded").performClick()
        assertEquals("the mask stays when the preset changes", 1, (model.active as Curves).strokes.size)
        rule.onNodeWithText("Channel").performClick()
        rule.onNodeWithContentDescription("Hide histogram").performClick()
        rule.onNodeWithContentDescription("Show histogram").assertExists()
        rule.onNodeWithContentDescription("Apply").performClick()
        settle()
        assertEquals(model.ops, model.store.loadSteps())
    }

    @Test fun eraseExpandAndFlash() {
        openPhoto()
        tool("Erase")
        // The sun in the test picture.
        val sun = androidx.compose.ui.geometry.Offset(.7f, .25f)
        rule.runOnUiThread { model.update(Erase(listOf(Stroke(listOf(sun.x, sun.y), .12f)))) }
        settle()
        rule.waitUntil(20_000) { model.shown!!.asAndroidBitmap().let { it.getPixel((it.width * .7f).toInt(), (it.height * .25f).toInt()) and 255 } < 180 }
        shot("erase")
        photoView.performTouchInput { click(center) }
        assertEquals(2, (model.active as Erase).strokes.size)
        rule.onNodeWithContentDescription("Cancel").performClick()
        settle()
        tool("Expand")
        rule.onNodeWithText("Left and right").performClick()
        rule.waitUntil(20_000) { model.shown!!.width > 1100 && !model.drawing }
        shot("expand")
        rule.onNodeWithContentDescription("Apply").performClick()
        settle()
        assertEquals(1, model.ops.size)
        tool("Flash camera")
        rule.onNodeWithText("Bubblegum").performClick()
        photoView.performTouchInput { swipe(center, center + androidx.compose.ui.geometry.Offset(0f, 120f), 200) }
        assertTrue((model.active as Flash).let { it.style == 2 && it.y > .45f })
    }

    @Test fun layersDrawText() {
        openPhoto()
        tool("Layers")
        rule.runOnUiThread { model.update(Layers(listOf(Layer(TextContent("Habari\nNubia", font = 1), width = .6f)))) }
        settle()
        photoView.performTouchInput {
            down(0, center - androidx.compose.ui.geometry.Offset(60f, 0f)); down(1, center + androidx.compose.ui.geometry.Offset(60f, 0f))
            repeat(6) { moveBy(0, androidx.compose.ui.geometry.Offset(-6f, -3f)); moveBy(1, androidx.compose.ui.geometry.Offset(6f, 3f)) }
            up(0); up(1)
        }
        val l = (model.active as Layers).layers.single()
        assertTrue("pinch resizes: ${l.width}", l.width > .65f && l.rotation != 0f)
        shot("layers")
    }

    @Test fun colourPop() {
        openPhoto()
        rule.onNodeWithText("Tools").performClick()
        shot("tools")
        rule.onNodeWithContentDescription("Search tools").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("color splash")
        rule.onNodeWithText("Colour pop").performClick()
        settle()
        rule.onNodeWithText("Orange").performClick()
        shot("colour-pop")
        assertEquals(listOf(NamedColor.ORANGE.pick()), (model.active as ColorPop).colors)
        photoView.performTouchInput { click(center + androidx.compose.ui.geometry.Offset(0f, height * .3f)) }
        assertEquals(2, (model.active as ColorPop).colors.size)
        rule.onNodeWithText("Show mask").performScrollTo().performClick()
        settle()
        rule.onNodeWithContentDescription("Apply").performClick()
        settle()
        assertFalse((model.ops.single() as ColorPop).showMask)
    }
}

/** Kept apart because the simulator never settles with a text field in any dialog, even a stock one, at the phone size used above. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class TextDialogTest {
    @get:Rule val rule = androidx.compose.ui.test.junit4.createComposeRule()

    @Test fun returnsWhatWasTyped() {
        var got = ""
        rule.setContent { TextDialog("Add text", "", "Add", {}) { got = it } }
        rule.onNodeWithText("Add").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextInput("Habari\nNubia")
        rule.onNodeWithText("Add").performClick()
        rule.runOnIdle { assertEquals("Habari\nNubia", got) }
    }
}
