package com.bismarkkoima.nubia

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bismarkkoima.nubia.core.*

private enum class Group(val label: String) { ALL("All"), REFINE("Refine"), COLOR("Colour"), FIX("Fix"), STYLE("Style"), RETRO("Retro 95"), ADD("Add") }

/** [prompt] is what the layers tool asks for first. [words] helps search find the tool by other names. */
private class Tool(
    val name: String, val icon: ImageVector, val group: Group, val words: String = "", val prompt: String? = null, val start: () -> EditOp?,
)

private val tools = listOf(
    Tool("Tune image", Icons.Outlined.Tune, Group.REFINE, "brightness contrast saturation ambiance shadows highlights warmth") { Tune() },
    Tool("Details", Icons.Outlined.Details, Group.REFINE, "sharpen structure") { Details() },
    Tool("Dehaze", Icons.Outlined.Cloud, Group.REFINE, "fog haze clear") { Dehaze() },
    Tool("Tonal contrast", Icons.Outlined.Contrast, Group.REFINE) { TonalContrast() },
    Tool("Curves", Icons.Outlined.ShowChart, Group.REFINE, "rgb levels histogram presets") { Curves() },
    Tool("Denoise", Icons.Outlined.Grain, Group.REFINE, "noise reduction clean night") { Denoise() },
    Tool("White balance", Icons.Outlined.Thermostat, Group.REFINE, "temperature tint") { WhiteBalance() },
    Tool("Colour pop", Icons.Outlined.Colorize, Group.COLOR, "color splash isolate separate single only red yellow green blue recolour") { ColorPop() },
    Tool("Colour mixer", Icons.Outlined.Palette, Group.COLOR, "color hsl hue saturation") { ColorMix() },
    Tool("Colour grade", Icons.Outlined.Gradient, Group.COLOR, "color split tone shadows highlights") { ColorGrade(shadowAmount = 35f, highAmount = 35f) },
    Tool("LUTs", Icons.Outlined.Movie, Group.COLOR, "cube film table") { Lut("") },
    Tool("Lens blur", Icons.Outlined.BlurOn, Group.REFINE, "bokeh focus") { LensBlur() },
    Tool("Vignette", Icons.Outlined.Vignette, Group.REFINE) { Vignette() },
    Tool("Selective", Icons.Outlined.MyLocation, Group.FIX, "point local") { Selective() },
    Tool("Brush", Icons.Outlined.Brush, Group.FIX, "dodge burn paint") { Brush() },
    Tool("Healing", Icons.Outlined.Healing, Group.FIX, "remove spot object") { Heal() },
    Tool("Erase", Icons.Outlined.AutoFixNormal, Group.FIX, "remove object person eraser clean") { Erase() },
    Tool("Expand", Icons.Outlined.OpenInFull, Group.FIX, "extend canvas outpaint uncrop") { Expand() },
    Tool("Head pose", Icons.Outlined.FaceRetouchingNatural, Group.FIX, "face turn nod tilt") { HeadPose() },
    Tool("Portrait", Icons.Outlined.Face, Group.FIX, "skin smooth face") { Portrait() },
    Tool("Background", Icons.Outlined.PersonRemove, Group.FIX, "remove cut out subject") { Background() },
    Tool("Crop", Icons.Outlined.Crop, Group.FIX) { Crop() },
    Tool("Rotate", Icons.Outlined.CropRotate, Group.FIX, "straighten flip mirror") { Rotate() },
    Tool("Perspective", Icons.Outlined.ViewInAr, Group.FIX, "skew") { Perspective() },
    Tool("Fit to size", Icons.Outlined.AspectRatio, Group.FIX, "whatsapp status instagram tiktok canvas") { FitCanvas() },
    Tool("HDR", Icons.Outlined.Landscape, Group.STYLE, "scape") { Hdr() },
    Tool("Drama", Icons.Outlined.Thunderstorm, Group.STYLE) { Hdr(85f, -8f, -35f) },
    Tool("Glow", Icons.Outlined.Flare, Group.STYLE, "glamour soft") { Glow() },
    Tool("Bloom", Icons.Outlined.WbSunny, Group.STYLE, "mist light dreamy") { Bloom() },
    Tool("Halation", Icons.Outlined.Lightbulb, Group.STYLE, "red glow film lights") { Halation() },
    Tool("Chromatic aberration", Icons.Outlined.FilterTiltShift, Group.STYLE, "rgb split fringe lens prism") { Fringe() },
    Tool("Film", Icons.Outlined.Theaters, Group.STYLE, "grain") { Film() },
    Tool("Vintage", Icons.Outlined.PhotoFilter, Group.STYLE, "sepia") { Vintage() },
    Tool("Retro", Icons.Outlined.CameraRoll, Group.STYLE, "light leak scratches") { Retro() },
    Tool("Grunge", Icons.Outlined.Texture, Group.STYLE) { Grunge() },
    Tool("Black & white", Icons.Outlined.FilterBAndW, Group.STYLE, "mono grey") { BlackWhite() },
    Tool("Noir", Icons.Outlined.NightsStay, Group.STYLE) { BlackWhite(BwFilter.RED, contrast = 60f, grain = 35f, vignette = 55f) },
    Tool("Flash camera", Icons.Outlined.FlashOn, Group.RETRO, "digicam digital camera party 2000s y2k direct") { Flash() },
    Tool("Digital 95", Icons.Outlined.Computer, Group.RETRO, "16 colours dither") { Digital() },
    Tool("Pixels", Icons.Outlined.GridOn, Group.RETRO, "pixelate mosaic") { Digital(DigitalStyle.PIXELS, size = 45f) },
    Tool("JPEG crush", Icons.Outlined.BrokenImage, Group.RETRO, "compress") { Digital(DigitalStyle.JPEG, size = 50f) },
    Tool("Tube screen", Icons.Outlined.Tv, Group.RETRO, "crt scanlines") { Digital(DigitalStyle.SCREEN, 80f, 50f) },
    Tool("Glitch", Icons.Outlined.ElectricBolt, Group.RETRO, "vhs") { Digital(DigitalStyle.GLITCH, 60f) },
    Tool("Window frame", Icons.Outlined.WebAsset, Group.RETRO, "desktop") { Frame(FrameStyle.WINDOW) },
    Tool("Stamp frame", Icons.Outlined.LocalPostOffice, Group.RETRO, "postage") { Frame(FrameStyle.STAMP) },
    Tool("Retro stamps", Icons.Outlined.DateRange, Group.ADD, "date rec", "stamp") { Layers() },
    Tool("Text", Icons.Outlined.TextFields, Group.ADD, "", "text") { Layers() },
    Tool("Stickers", Icons.Outlined.EmojiEmotions, Group.ADD, "emoji", "sticker") { Layers() },
    Tool("Layers", Icons.Outlined.Layers, Group.ADD, "photo overlay") { Layers() },
    Tool("Patterns", Icons.Outlined.Apps, Group.ADD, "checker dots hearts bricks") { Pattern() },
    Tool("Double exposure", Icons.Outlined.Exposure, Group.ADD, "blend overlay two photos") { null },
    Tool("Frames", Icons.Outlined.FilterFrames, Group.ADD, "border") { Frame() },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(model: EditorModel) {
    if (model.active != null) { ToolScreen(model); return }
    BackHandler { model.screen = Screen.HOME }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var stack by remember { mutableStateOf(false) }
    var comparing by remember { mutableStateOf(false) }
    LaunchedEffect(model.before, tab) { if (tab == 0) model.loadThumbs() }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().bevel().padding(6.dp)) {
            TitleBar95("Nubia", { model.screen = Screen.HOME })
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                IconBtn95(Icons.AutoMirrored.Outlined.Undo, "Undo", model::undo, model.canUndo)
                IconBtn95(Icons.AutoMirrored.Outlined.Redo, "Redo", model::redo, model.canRedo)
                Btn95({ stack = true }, Modifier.weight(1f), model.ops.isNotEmpty()) { Text(if (model.ops.isEmpty()) "No steps yet" else "Steps: ${model.ops.size}") }
                Row(
                    Modifier.height(48.dp).padding(vertical = 3.dp).bevel(!comparing).semantics { contentDescription = "Hold to see the original" }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown()
                                comparing = true
                                waitForUpOrCancellation()
                                comparing = false
                            }
                        }.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) { Icon(Icons.Outlined.Compare, null, Modifier.size(22.dp)) }
            }
        }
        PhotoView(if (comparing) model.before else model.shown, "Your photo", Modifier.weight(1f).fillMaxWidth().padding(8.dp))
        Box(Modifier.fillMaxWidth().then(if (tab == 1) Modifier.weight(1.5f) else Modifier.height(262.dp)).bevel().padding(vertical = 6.dp, horizontal = 4.dp)) {
            when (tab) {
                0 -> LooksPanel(model)
                1 -> ToolsPanel(model)
                else -> ExportPanel(model)
            }
        }
        Row(Modifier.fillMaxWidth().bevel().padding(5.dp), Arrangement.spacedBy(6.dp)) {
            listOf("Looks", "Tools", "Export").forEachIndexed { i, t ->
                Btn95({ tab = i }, Modifier.weight(1f).semantics { selected = tab == i }, on = tab == i) { Text(t) }
            }
        }
    }

    if (stack) Dialog95("Steps", { stack = false }, { Btn95({ stack = false }) { Text("Done") } }) {
        Text("Tap a step to change it.", style = MaterialTheme.typography.bodyMedium)
        Column(Modifier.padding(top = 8.dp).verticalScroll(rememberScrollState())) {
            model.ops.forEachIndexed { i, op ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Btn95({ stack = false; model.editStep(i) }, Modifier.weight(1f)) { Text("${i + 1}. ${op.title}", Modifier.weight(1f)) }
                    IconBtn95(Icons.Outlined.Delete, "Remove ${op.title}", { model.removeStep(i); if (model.ops.isEmpty()) stack = false })
                }
            }
        }
    }
}

@Composable
private fun ToolsPanel(model: EditorModel) {
    val double = photoPicker { uri ->
        model.addAsset(uri) { model.openTool(Layers(listOf(Layer(PhotoContent(it), width = 1f, opacity = 60f, blend = BlendMode.LIGHTEN)))) }
    }
    var group by rememberSaveable { mutableStateOf(Group.ALL) }
    var byName by rememberSaveable { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    // Accepts both spellings, "color" and "colour".
    fun norm(s: String) = s.lowercase().replace("colour", "color")
    val list = tools.filter { t ->
        if (searching && query.isNotBlank()) norm(t.name + " " + t.words).contains(norm(query.trim())) else group == Group.ALL || t.group == group
    }.let { l -> if (byName) l.sortedBy { it.name } else l }

    Column {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn95(if (searching) Icons.Outlined.Close else Icons.Outlined.Search, if (searching) "Close search" else "Search tools", { searching = !searching; query = "" })
            if (searching) BasicTextField(
                query, { query = it.take(40) }, Modifier.weight(1f).padding(horizontal = 6.dp).semantics { contentDescription = "Search tools" }, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink),
                decorationBox = { Box(Modifier.fillMaxWidth().height(42.dp).bevel(false, Color(0xFFFBF8F1)).padding(horizontal = 12.dp), Alignment.CenterStart) { it() } },
            ) else Box(Modifier.weight(1f)) { Chips(Group.entries, group, { it.label }) { group = it } }
            Btn95({ byName = !byName }, Modifier.padding(end = 6.dp).semantics { contentDescription = "Sort by name"; selected = byName }, on = byName) { Text("AZ") }
        }
        if (list.isEmpty()) Text("No tool matches \"$query\".", Modifier.padding(20.dp))
        LazyVerticalGrid(GridCells.Adaptive(108.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(6.dp)) {
            items(list, key = { it.name }) { t ->
                Column(
                    Modifier.clickable(role = Role.Button) {
                        val op = t.start()
                        if (op == null) double() else { model.layerPrompt = t.prompt; model.openTool(op) }
                    }.heightIn(min = 92.dp).padding(vertical = 10.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(t.icon, null, Modifier.size(30.dp), tint = Nile)
                    Text(t.name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun LooksPanel(model: EditorModel) {
    val context = LocalContext.current
    val send: (Intent) -> Unit = { context.startActivity(it) }
    var naming by remember { mutableStateOf(false) }
    var qr by remember { mutableStateOf<Pair<Preset, com.bismarkkoima.nubia.core.Image>?>(null) }
    val import = rememberLauncherForActivityResult(OpenDocument()) { if (it != null) model.importLook(it) }
    val chosen = model.chosenLook
    val mine = chosen != null && chosen in model.looks

    Column {
        LazyRow(contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(model.looks + builtInLooks) { p ->
                val on = p == chosen
                Column(Modifier.width(84.dp).clickable(onClickLabel = if (on) "Take off" else "Apply") { model.toggleLook(p) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(84.dp).bevel(!on, if (on) Gold else Sand).padding(if (on) 6.dp else 4.dp)) {
                        model.lookThumbs[p]?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    }
                    Text(p.name, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        ScrollRow {
            Btn95({ naming = true }, enabled = model.ops.isNotEmpty()) { Text("Save as look") }
            Btn95({ import.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "image/*")) }) { Text("Add from file or QR") }
        }
        if (chosen != null) ScrollRow {
            Btn95({ model.shareLook(chosen, send) }) { Text("Share file") }
            Btn95({
                val code = writeQr(chosen)
                if (code == null) model.message = "This look has too many steps for a QR code. Share it as a file instead." else qr = chosen to code
            }) { Text("Show QR") }
            if (mine) Btn95({ model.deleteLook(chosen) }) { Text("Delete") }
        }
    }

    if (naming) TextDialog("Name this look", "", "Save", { naming = false }) { model.saveLook(it) }
    qr?.let { (p, img) ->
        Dialog95(p.name, { qr = null }, { Btn95({ model.shareQr(img, send); qr = null }, primary = true) { Text("Share picture") } }) {
            Image(remember(img) { img.toBitmap().asImageBitmap() }, "QR code for ${p.name}", Modifier.fillMaxWidth().aspectRatio(1f))
            Text("To use it, save a picture of this code. Then choose Add from file or QR in Nubia.", Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun ExportPanel(model: EditorModel) {
    val context = LocalContext.current
    val sizes = listOf("Full" to EXPORT_SIDE * 2, "Large · 2048" to 2048, "Small · 1080" to 1080)
    var size by remember { mutableStateOf(sizes[0]) }
    var png by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
        Chips(sizes, size, { it.first }) { size = it }
        Chips(listOf(false, true), png, { if (it) "PNG" else "JPEG" }) { png = it }
        Text("Cut-outs are always saved as PNG to stay transparent.", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.spacedBy(12.dp)) {
            Btn95({ model.save(size.second, png) }, Modifier.weight(1f), primary = true) { Text("Save copy") }
            Btn95({ model.share(size.second, png) { context.startActivity(it) } }, Modifier.weight(1f)) { Text("Share") }
        }
    }
}

@Composable
fun TextDialog(title: String, initial: String, action: String, onClose: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    Dialog95(title, onClose, {
        Btn95(onClose) { Text("Cancel") }
        Btn95({ onClose(); onDone(text) }, enabled = text.isNotBlank(), primary = true) { Text(action) }
    }) {
        BasicTextField(
            text, { text = it.take(200) }, Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink),
            decorationBox = { Box(Modifier.fillMaxWidth().bevel(false, Color(0xFFFBF8F1)).padding(14.dp)) { it() } },
        )
    }
}
