package com.bismarkkoima.nubia

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.bismarkkoima.nubia.core.*

val imagesOnly = PickVisualMediaRequest(PickVisualMedia.ImageOnly)

@Composable
fun photoPicker(onPick: (Uri) -> Unit): () -> Unit {
    val l = rememberLauncherForActivityResult(PickVisualMedia()) { if (it != null) onPick(it) }
    return { l.launch(imagesOnly) }
}

@Composable
fun manyPhotosPicker(max: Int, onPick: (List<Uri>) -> Unit): () -> Unit {
    val l = rememberLauncherForActivityResult(PickMultipleVisualMedia(max)) { if (it.isNotEmpty()) onPick(it.take(max)) }
    return { l.launch(imagesOnly) }
}

@Composable
fun HomeScreen(model: EditorModel) {
    val open = photoPicker(model::open)
    val collage = manyPhotosPicker(9, model::startCollage)
    var batchLook by remember { mutableStateOf<Preset?>(null) }
    var choosing by remember { mutableStateOf(false) }
    val batch = manyPhotosPicker(50) { uris -> batchLook?.let { model.batch(it, uris) } }

    Box(Modifier.fillMaxSize()) {
        Wallpaper(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.Bottom, Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(260.dp))
            Window95("Nubia", Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                Column(Modifier.padding(12.dp), Arrangement.spacedBy(4.dp)) {
                    HomeRow(Icons.Outlined.AddPhotoAlternate, "Open a photo", true, open)
                    if (model.canResume) HomeRow(Icons.Outlined.History, "Continue last edit") { model.resume() }
                    HomeRow(Icons.Outlined.Dashboard, "Make a collage", onClick = collage)
                    HomeRow(Icons.Outlined.AutoAwesomeMotion, "One look on many photos") { choosing = true }
                }
            }
        }
    }

    if (choosing) Dialog95("Choose a look", { choosing = false }, { Btn95({ choosing = false }) { Text("Cancel") } }) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            for (p in model.looks + builtInLooks) Btn95({ batchLook = p; choosing = false; batch() }, Modifier.fillMaxWidth()) { Text(p.name) }
        }
    }
}

@Composable
private fun HomeRow(icon: ImageVector, label: String, primary: Boolean = false, onClick: () -> Unit) {
    Btn95(onClick, Modifier.fillMaxWidth().heightIn(min = 58.dp), primary = primary) {
        Icon(icon, null)
        Text(label, Modifier.padding(start = 12.dp).weight(1f), style = MaterialTheme.typography.titleMedium)
    }
}

/** A blocky desert dusk, drawn on a coarse grid like an old desktop picture. */
@Composable
private fun Wallpaper(modifier: Modifier) {
    val picture = remember { wallpaper(120, 260).toBitmap().asImageBitmap() }
    Image(picture, null, modifier, contentScale = ContentScale.Crop, filterQuality = FilterQuality.None)
}

private fun wallpaper(w: Int, h: Int): com.bismarkkoima.nubia.core.Image {
    val sky = intArrayOf(0x1D2560, 0x34357C, 0x5A4589, 0x8E5487, 0xC4677A, 0xE8875F, 0xF5AE55, 0xF9CF7A)
    val img = com.bismarkkoima.nubia.core.Image(w, h)
    val ground = h * .56f
    class Pyramid(val x: Float, val top: Float, val half: Float, val light: Int, val dark: Int)
    val pyramids = listOf(
        Pyramid(w * .22f, ground - 34, 17f, 0x8A4A3A, 0x5E2F2B), Pyramid(w * .5f, ground - 62, 30f, 0xD9693A, 0x8E3A22), Pyramid(w * .8f, ground - 40, 20f, 0xE9B86A, 0xA9743F),
    )
    for (y in 0 until h) for (x in 0 until w) {
        // Alternate pixels between two bands give the dithered steps.
        val band = y / ground * (sky.size - 1) + if ((x + y) % 2 == 0) .25f else -.25f
        var c = sky[band.toInt().coerceIn(sky.indices)]
        val sx = x - w * .74f
        val sy = y - ground * .42f
        if (sx * sx + sy * sy < 81) c = 0xFFE9B0
        for (p in pyramids) {
            val t = (y - p.top) / (ground - p.top)
            if (y < ground && t >= 0 && kotlin.math.abs(x - p.x) <= p.half * t) c = if (x - p.x < p.half * t * .3f) p.light else p.dark
        }
        if (y >= ground) c = if ((x * 3 + y * 7) % 11 == 0) 0xC98A4B else if (y < ground + 5) 0xE0A65C else 0xD69850
        img.px[y * w + x] = c or 0xFF000000.toInt()
    }
    return img
}

@Composable
fun CollageScreen(model: EditorModel) {
    BackHandler { model.screen = Screen.HOME }
    val c = model.collage
    var cell by remember { mutableIntStateOf(0) }
    val pick = photoPicker { model.setCollagePhoto(cell, it) }
    val touch = object : PhotoTouch() {
        private fun hit(p: Offset): Int {
            val rects = model.collage.cellRects(1000, (1000 / model.collage.size.ratio).toInt())
            val h = 1000 / model.collage.size.ratio
            return rects.indexOfFirst { p.x * 1000 >= it.left && p.x * 1000 < it.left + it.w && p.y * h >= it.top && p.y * h < it.top + it.h }
        }
        override fun down(p: Offset, rect: androidx.compose.ui.geometry.Rect) {
            CollageDrag.cell = hit(p)
            CollageDrag.start = model.collage.views.getOrElse(CollageDrag.cell) { CellView() }
        }
        override fun drag(p: Offset, total: Offset) {
            val i = CollageDrag.cell
            val area = model.collage.template.cells.getOrNull(i) ?: return
            val s = CollageDrag.start
            model.updateCollage(model.collage.withView(i, s.copy(
                panX = (s.panX - total.x / area.w * 2).coerceIn(-1f, 1f), panY = (s.panY - total.y / area.h * 2).coerceIn(-1f, 1f),
            )))
        }
        override fun tap(p: Offset) { val i = hit(p); if (i >= 0) { cell = i; pick() } }
        override fun pinch(center: Offset, pan: Offset, zoom: Float, rotation: Float): Boolean {
            val i = hit(center)
            if (i >= 0) {
                val v = model.collage.views.getOrElse(i) { CellView() }
                model.updateCollage(model.collage.withView(i, v.copy(zoom = (v.zoom * zoom).coerceIn(1f, 8f))))
            }
            return true
        }
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().bevel().padding(6.dp)) {
            TitleBar95("Collage", { model.screen = Screen.HOME })
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                Btn95(model::editCollage, Modifier.weight(1f)) { Text("Edit") }
                Btn95(model::saveCollage, Modifier.weight(1f), primary = true) { Text("Save") }
            }
        }
        PhotoView(model.collageShown, "Collage. Tap a tile to change its photo.", Modifier.weight(1f).fillMaxWidth().padding(12.dp), touch)
        Column(Modifier.fillMaxWidth().bevel().padding(vertical = 8.dp)) {
            Chips(collageTemplates, c.template, { "${it.name} · ${it.cells.size}" }) { model.updateCollage(c.copy(template = it)) }
            Chips(sizeTemplates, c.size, { it.name }) { model.updateCollage(c.copy(size = it)) }
            LabelledSlider("Gap", c.gap, 0f, 100f) { model.updateCollage(model.collage.copy(gap = it)) }
            LabelledSlider("Corners", c.corner, 0f, 100f) { model.updateCollage(model.collage.copy(corner = it)) }
            Swatches(c.color) { model.updateCollage(c.copy(color = it)) }
        }
    }
}

/** Kept outside the composable because it is recreated while a drag goes on. */
private object CollageDrag {
    var cell = -1
    var start = CellView()
}
