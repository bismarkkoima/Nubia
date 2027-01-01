package com.bismarkkoima.nubia

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as Outline
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bismarkkoima.nubia.core.*
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Working state of the open tool that is not part of the step itself. */
class ToolState {
    var param by mutableIntStateOf(0)
    var selected by mutableIntStateOf(0)
    var brushSize by mutableFloatStateOf(30f)
    var erase by mutableStateOf(false)
    var stroke by mutableStateOf(emptyList<Offset>())
    var ratio by mutableStateOf<Float?>(null)
    var rect = Rect.Zero
    var startOp: EditOp? = null
    var handle = 0 to 0
    /** Colour pop: 0 picks a colour from the photo, 1 paints to keep, 2 paints to remove. */
    var popMode by mutableIntStateOf(0)
    /** Curves: 0 edits a channel, 1 shows the presets, 2 paints where the curves show. */
    var curveTab by mutableIntStateOf(0)
    fun paints(op: EditOp) = op is Brush || op is Heal || op is Erase || (op is Curves && curveTab == 2) || op is Background || (op is ColorPop && popMode > 0)
    val strokeRadius get() = .008f + brushSize / 100f * .1f
}


@Composable
fun ToolScreen(model: EditorModel) {
    val op = model.active ?: return
    val state = remember { ToolState() }
    BackHandler { model.cancelTool() }
    val touch = remember(model, state) { ToolTouch(model, state) }

    Column(Modifier.fillMaxSize()) {
        PhotoView(model.shown, "Your photo", Modifier.weight(1f).fillMaxWidth().padding(8.dp), touch) { r -> drawTool(op, state, r) }
        Column(Modifier.fillMaxWidth().heightIn(max = 344.dp).bevel().verticalScroll(rememberScrollState()).padding(vertical = 8.dp), Arrangement.spacedBy(4.dp)) {
            ToolOptions(model, op, state)
            val params = op.params()
            if (params.isNotEmpty()) {
                val p = params[state.param.coerceIn(params.indices)]
                if (params.size > 1) Chips(params.indices.toList(), params.indexOf(p), { params[it].label }) { state.param = it }
                LabelledSlider(p.label, p.value, p.min, p.max, { model.active?.let { model.update(it) } }) { v ->
                    model.active?.params()?.getOrNull(params.indexOf(p))?.let { model.update(it.set(v), dragging = true) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().bevel().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn95(Icons.Outlined.Close, "Cancel", model::cancelTool)
            Text(if (model.drawing) "Working…" else op.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconBtn95(Icons.Outlined.Check, "Apply", model::applyTool, primary = true)
        }
    }
}

private class ToolTouch(val model: EditorModel, val s: ToolState) : PhotoTouch() {
    override fun down(p: Offset, rect: Rect) {
        val op = model.active ?: return
        s.rect = rect
        s.startOp = op
        when (op) {
            is Crop -> {
                // About 28dp of reach on a typical phone.
                val nx = 80f / rect.width
                val ny = 80f / rect.height
                val inY = p.y > op.top - ny && p.y < op.bottom + ny
                val inX = p.x > op.left - nx && p.x < op.right + nx
                val hx = if (!inY) 0 else if (abs(p.x - op.left) < nx) -1 else if (abs(p.x - op.right) < nx) 1 else 0
                val hy = if (!inX) 0 else if (abs(p.y - op.top) < ny) -1 else if (abs(p.y - op.bottom) < ny) 1 else 0
                s.handle = hx to hy
            }
            is Selective -> near(op, p)?.let { s.selected = it }
            else -> if (s.paints(op)) s.stroke = listOf(p)
        }
    }

    private fun near(op: Selective, p: Offset): Int? = op.points.indices
        .minByOrNull { hypot((op.points[it].x - p.x) * s.rect.width, (op.points[it].y - p.y) * s.rect.height) }
        ?.takeIf { hypot((op.points[it].x - p.x) * s.rect.width, (op.points[it].y - p.y) * s.rect.height) < 110f }

    override fun drag(p: Offset, total: Offset) {
        val start = s.startOp ?: return
        when (start) {
            is Crop -> model.update(start.dragged(s.handle.first, s.handle.second, total.x, total.y, s.ratio))
            is Selective -> start.points.getOrNull(s.selected)?.let { c ->
                move(start.copy(points = start.points.replaced(s.selected, c.copy(x = (c.x + total.x).coerceIn(0f, 1f), y = (c.y + total.y).coerceIn(0f, 1f)))))
            }
            is Vignette -> move(start.copy(x = (start.x + total.x).coerceIn(0f, 1f), y = (start.y + total.y).coerceIn(0f, 1f)))
            is LensBlur -> move(start.copy(x = (start.x + total.x).coerceIn(0f, 1f), y = (start.y + total.y).coerceIn(0f, 1f)))
            is Flash -> move(start.copy(x = (start.x + total.x).coerceIn(0f, 1f), y = (start.y + total.y).coerceIn(0f, 1f)))
            is HeadPose -> move(start.copy(x = (start.x + total.x).coerceIn(0f, 1f), y = (start.y + total.y).coerceIn(0f, 1f)))
            is Layers -> start.layers.getOrNull(s.selected)?.let { l ->
                move(start.copy(layers = start.layers.replaced(s.selected, l.copy(x = (l.x + total.x).coerceIn(0f, 1f), y = (l.y + total.y).coerceIn(0f, 1f)))))
            }
            else -> if (s.paints(start)) s.stroke = s.stroke + p else {
                // Swiping sideways anywhere on the photo changes the chosen slider.
                val q = start.params().getOrNull(s.param) ?: start.params().firstOrNull() ?: return
                move(q.set((q.value + total.x * (q.max - q.min) * .8f).coerceIn(q.min, q.max).roundToInt().toFloat()))
            }
        }
    }

    private fun move(op: EditOp) = model.update(op, dragging = true)

    override fun up() {
        if (s.stroke.isNotEmpty()) finishStroke() else model.active?.let { model.update(it) }
        s.startOp = null
    }

    private fun finishStroke() {
        // Drop points closer than a fifth of the brush, to keep saved edits small.
        val gap = s.strokeRadius * .2f
        val kept = s.stroke.fold(mutableListOf<Offset>()) { acc, p -> if (acc.isEmpty() || (p - acc.last()).getDistance() > gap) acc.add(p); acc }
        val stroke = Stroke(kept.flatMap { listOf(it.x, it.y) }, s.strokeRadius, s.erase)
        s.stroke = emptyList()
        when (val op = model.active) {
            is Brush -> model.update(op.copy(strokes = op.strokes + stroke))
            is Heal -> model.update(op.copy(strokes = op.strokes + stroke.copy(erase = false)))
            is Erase -> model.update(op.copy(strokes = op.strokes + stroke.copy(erase = false)))
            is Curves -> model.update(op.copy(strokes = op.strokes + stroke))
            is Background -> model.update(op.copy(strokes = op.strokes + stroke))
            is ColorPop -> model.update(op.copy(strokes = op.strokes + stroke.copy(erase = s.popMode == 2)))
            else -> {}
        }
    }

    override fun cancel() {
        s.stroke = emptyList()
        val start = s.startOp
        if (start != null && model.active != null && model.active != start) model.update(start)
        s.startOp = null
    }

    override fun tap(p: Offset) {
        val op = model.active ?: return
        if (s.paints(op)) { s.stroke = listOf(p); finishStroke(); return }
        if (op is ColorPop) {
            val c = model.baseImage?.let { pickColor(it, p.x, p.y) }
            if (c == null) model.message = "That spot is almost grey. Tap somewhere with more colour."
            else model.update(op.copy(colors = (op.colors + c).takeLast(8)))
        }
        if (op is Selective && p.x in 0f..1f && p.y in 0f..1f) {
            val hit = near(op, p)
            if (hit != null) s.selected = hit
            else if (op.points.size < 8) { s.selected = op.points.size; model.update(op.copy(points = op.points + ControlPoint(p.x, p.y, brightness = 20f))) }
        }
        if (op is Layers) {
            val hit = op.layers.indices.lastOrNull { i ->
                val l = op.layers[i]
                abs(p.x - l.x) < l.width / 2 && abs(p.y - l.y) * s.rect.height < l.width * s.rect.width / 2
            }
            if (hit != null) s.selected = hit
        }
    }

    override fun pinch(center: Offset, pan: Offset, zoom: Float, rotation: Float): Boolean {
        val op = model.active as? Layers ?: return false
        val l = op.layers.getOrNull(s.selected) ?: return false
        model.update(op.copy(layers = op.layers.replaced(s.selected, l.copy(
            x = (l.x + pan.x).coerceIn(0f, 1f), y = (l.y + pan.y).coerceIn(0f, 1f),
            width = (l.width * zoom).coerceIn(.05f, 5f), rotation = (l.rotation + rotation) % 360f,
        ))), dragging = true)
        return true
    }
}

fun <T> List<T>.replaced(i: Int, v: T): List<T> = mapIndexed { j, o -> if (i == j) v else o }

private fun DrawScope.drawTool(op: EditOp, s: ToolState, r: Rect) {
    fun at(x: Float, y: Float) = Offset(r.left + x * r.width, r.top + y * r.height)
    val long = max(r.width, r.height)
    if (s.stroke.isNotEmpty()) {
        val c = (if (if (op is ColorPop) s.popMode == 2 else s.erase && op !is Heal && op !is Erase) Color(0xFF6FA8FF) else Color(0xFFFF5A4A)).copy(alpha = .45f)
        val w = s.strokeRadius * long * 2
        if (s.stroke.size == 1) drawCircle(c, w / 2, at(s.stroke[0].x, s.stroke[0].y))
        else drawPath(Path().apply { s.stroke.forEachIndexed { i, p -> val q = at(p.x, p.y); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) } }, c, style = Outline(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    when (op) {
        is Crop -> {
            val a = at(op.left, op.top)
            val b = at(op.right, op.bottom)
            val shade = Color(0xB0000000)
            drawRect(shade, r.topLeft, Size(r.width, a.y - r.top))
            drawRect(shade, Offset(r.left, b.y), Size(r.width, r.bottom - b.y))
            drawRect(shade, Offset(r.left, a.y), Size(a.x - r.left, b.y - a.y))
            drawRect(shade, Offset(b.x, a.y), Size(r.right - b.x, b.y - a.y))
            val size = Size(b.x - a.x, b.y - a.y)
            for (i in 1..2) {
                drawLine(Color(0x80FFFFFF), Offset(a.x + size.width * i / 3, a.y), Offset(a.x + size.width * i / 3, b.y))
                drawLine(Color(0x80FFFFFF), Offset(a.x, a.y + size.height * i / 3), Offset(b.x, a.y + size.height * i / 3))
            }
            drawRect(Color.White, a, size, style = Outline(2.dp.toPx()))
            for (x in listOf(a.x, b.x)) for (y in listOf(a.y, b.y)) drawCircle(Gold, 7.dp.toPx(), Offset(x, y))
        }
        is Rotate, is Perspective -> for (i in 1..5) {
            drawLine(Color(0x50FFFFFF), at(i / 6f, 0f), at(i / 6f, 1f))
            drawLine(Color(0x50FFFFFF), at(0f, i / 6f), at(1f, i / 6f))
        }
        is Selective -> op.points.forEachIndexed { i, p ->
            val c = at(p.x, p.y)
            if (i == s.selected) drawCircle(Gold.copy(alpha = .6f), p.radius / 100 * long, c, style = Outline(1.5.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = .5f), 12.dp.toPx(), c)
            drawCircle(if (i == s.selected) Gold else Color.White, 9.dp.toPx(), c)
        }
        is Vignette -> marker(at(op.x, op.y))
        is Flash -> marker(at(op.x, op.y))
        is HeadPose -> {
            // The same oval that the engine turns.
            val rx = (.05f + op.size / 100 * .45f) * long * .8f
            drawOval(Color.White.copy(alpha = .7f), at(op.x, op.y) - Offset(rx, rx * 1.3f), Size(rx * 2, rx * 2.6f), style = Outline(1.5.dp.toPx()))
            marker(at(op.x, op.y))
        }
        is LensBlur -> {
            val c = at(op.x, op.y)
            val rad = max(op.size / 200f * long, 2f)
            if (op.linear) rotate(op.angle, c) {
                for (y in listOf(-rad, rad)) drawLine(Color.White.copy(alpha = .7f), c + Offset(-long, y), c + Offset(long, y), 1.5.dp.toPx())
            } else drawCircle(Color.White.copy(alpha = .7f), rad, c, style = Outline(1.5.dp.toPx()))
            marker(c)
        }
        is Layers -> op.layers.getOrNull(s.selected)?.let { l -> marker(at(l.x, l.y)) }
        else -> {}
    }
}

private fun DrawScope.marker(c: Offset) {
    drawCircle(Color.Black.copy(alpha = .4f), 9.dp.toPx(), c)
    drawCircle(Gold, 6.dp.toPx(), c)
}

@Composable
private fun ToolOptions(model: EditorModel, op: EditOp, s: ToolState) {
    when (op) {
        is Tune -> AutoButton { model.baseImage?.let { model.update(autoTune(it)) } }
        is WhiteBalance -> AutoButton { model.baseImage?.let { model.update(autoWhiteBalance(it)) } }
        is Curves -> CurveOptions(model, op, s)
        is Crop -> {
            val ratios = listOf("Free" to null, "Square" to 1f, "4:5" to .8f, "3:4" to .75f, "2:3" to 2f / 3, "9:16" to .5625f, "4:3" to 4f / 3, "3:2" to 1.5f, "16:9" to 16f / 9)
            var chosen by remember { mutableStateOf(ratios[0]) }
            Chips(ratios, chosen, { it.first }) { r ->
                chosen = r
                val b = model.baseImage
                s.ratio = if (b == null) null else r.second?.let { it * b.h / b.w }
                s.ratio?.let { model.update(centredCrop(it)) }
            }
        }
        is Rotate -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            // Turning after a mirror goes the other way unless the mirror is swapped to the other axis.
            IconBtn95(Icons.Outlined.RotateLeft, "Turn left", { model.update(op.copy(quarterTurns = (op.quarterTurns + 3) % 4, flipH = op.flipV, flipV = op.flipH)) })
            IconBtn95(Icons.Outlined.RotateRight, "Turn right", { model.update(op.copy(quarterTurns = (op.quarterTurns + 1) % 4, flipH = op.flipV, flipV = op.flipH)) })
            IconBtn95(Icons.Outlined.Flip, "Mirror", { model.update(op.copy(flipH = !op.flipH)) })
            Btn95({ model.update(op.copy(flipV = !op.flipV)) }) { Text("Upside down") }
        }
        is Selective -> SelectiveOptions(model, op, s)
        is Brush -> {
            Chips(BrushEffect.entries, op.effect, { it.label }) { model.update(op.copy(effect = it)) }
            StrokeOptions(s, "Paint", "Erase", op.strokes) { model.update(op.copy(strokes = it)) }
        }
        is Heal -> {
            Hint(if (op.strokes.isEmpty()) "Tap or paint over a spot to remove it." else "Paint again if something is left.")
            StrokeOptions(s, null, null, op.strokes) { model.update(op.copy(strokes = it)) }
        }
        is Erase -> {
            Hint(if (op.strokes.isEmpty()) "Paint over what you want gone, and a little around it." else "Paint again if something is left.")
            StrokeOptions(s, null, null, op.strokes) { model.update(op.copy(strokes = it)) }
        }
        is Expand -> {
            Chips(ExpandFill.entries, op.fill, { it.label }) { model.update(op.copy(fill = it)) }
            if (op.fill == ExpandFill.COLOR) Swatches(op.color) { model.update(op.copy(color = it)) }
            ScrollRow {
                fun room(name: String, l: Float, r: Float, t: Float, b: Float) = name to op.copy(left = l, right = r, top = t, bottom = b)
                for ((name, o) in listOf(room("All sides", 20f, 20f, 20f, 20f), room("Left and right", 30f, 30f, 0f, 0f), room("Top and bottom", 0f, 0f, 30f, 30f)))
                    Choice95(name, op == o) { model.update(o) }
            }
            if (op.fill == ExpandFill.SMART) Hint("Works best a little at a time, on sky, walls, sand and plants.")
        }
        is Flash -> {
            Chips(flashGrades.indices.toList(), op.style, { flashGrades[it].name }) { model.update(op.copy(style = it)) }
            Hint("Drag on the photo to move the flash onto a face.")
        }
        is Fringe -> Chips(listOf(false, true), op.shift, { if (it) "One direction" else "From the middle" }) { model.update(op.copy(shift = it)) }
        is HeadPose -> Hint("Drag the oval onto the face and set Head size to fit. Small turns look best.")
        is Background -> BackgroundOptions(model, op, s)
        is Film -> Chips(filmGrades.indices.toList(), op.style, { filmGrades[it].name }) { model.update(op.copy(style = it)) }
        is Vintage -> Chips(vintageGrades.indices.toList(), op.style, { vintageGrades[it].name }) { model.update(op.copy(style = it)) }
        is Retro -> {
            Chips(retroGrades.indices.toList(), op.style, { retroGrades[it].name }) { model.update(op.copy(style = it)) }
            ShuffleButton { model.update(op.copy(seed = op.seed % 999 + 1)) }
        }
        is Grunge -> {
            Chips(grungeGrades.indices.toList(), op.style, { grungeGrades[it].name }) { model.update(op.copy(style = it)) }
            ShuffleButton { model.update(op.copy(seed = op.seed % 999 + 1)) }
        }
        is BlackWhite -> Chips(BwFilter.entries, op.filter, { it.label }) { model.update(op.copy(filter = it)) }
        is LensBlur -> Chips(listOf(false, true), op.linear, { if (it) "Straight" else "Round" }) { model.update(op.copy(linear = it)) }
        is Frame -> {
            Chips(FrameStyle.entries, op.style, { it.label }) { model.update(op.copy(style = it)) }
            Swatches(op.color) { model.update(op.copy(color = it)) }
        }
        is FitCanvas -> {
            Chips(sizeTemplates, sizeTemplates.firstOrNull { it.ratio == op.ratio }, { it.name }) { model.update(op.copy(ratio = it.ratio)) }
            Chips(CanvasFill.entries, op.fill, { it.label }) { model.update(op.copy(fill = it)) }
            if (op.fill == CanvasFill.COLOR) Swatches(op.color) { model.update(op.copy(color = it)) }
        }
        is Layers -> LayerOptions(model, op, s)
        is Vignette -> Hint("Drag on the photo to move the centre.")
        is ColorPop -> ColorPopOptions(model, op, s)
        is ColorMix -> {
            val i = s.selected.coerceIn(0, 7)
            val b = op.bands.getOrElse(i) { Band() }
            ScrollRow { for (n in NamedColor.entries) Choice95(n.label, i == n.ordinal, Color(n.swatch)) { s.selected = n.ordinal } }
            fun set(v: Band) = model.update(ColorMix(List(8) { if (it == i) v else op.bands.getOrElse(it) { Band() } }), true)
            val done: () -> Unit = { model.active?.let { model.update(it) } }
            LabelledSlider("Shift", b.hue, -100f, 100f, done) { set(b.copy(hue = it)) }
            LabelledSlider("Saturation", b.saturation, -100f, 100f, done) { set(b.copy(saturation = it)) }
            LabelledSlider("Lightness", b.lightness, -100f, 100f, done) { set(b.copy(lightness = it)) }
            Btn95({ model.update(ColorMix()) }, Modifier.padding(horizontal = 10.dp)) { Text("Reset") }
        }
        is Digital -> {
            Chips(DigitalStyle.entries, op.style, { it.label }) { model.update(op.copy(style = it)) }
            if (op.style == DigitalStyle.GLITCH) ShuffleButton { model.update(op.copy(seed = op.seed % 999 + 1)) }
        }
        is Pattern -> {
            Chips(PatternStyle.entries, op.style, { it.label }) { model.update(op.copy(style = it)) }
            Chips(listOf(false, true), op.behind, { if (it) "Behind a cut-out" else "Over the photo" }) { model.update(op.copy(behind = it)) }
            if (op.behind && model.baseImage?.hasTransparency() == false) Hint("Use Background, then Cut out, first. The pattern fills the clear part.")
            Swatches(op.color) { model.update(op.copy(color = it)) }
            if (op.behind) Swatches(op.back) { model.update(op.copy(back = it)) }
        }
        is Lut -> {
            val import = rememberLauncherForActivityResult(OpenDocument()) { if (it != null) model.importLut(it) }
            if (model.luts.isEmpty()) Hint("A LUT is a ready-made colour style. Add any 3D .cube file from your phone.")
            else Chips(model.luts, op.id, { it }) { model.update(op.copy(id = it)) }
            Btn95({ import.launch(arrayOf("*/*")) }, Modifier.padding(horizontal = 10.dp)) { Text("Add .cube file") }
        }
        is Details, is Perspective, is Hdr, is Glow, is TonalContrast, is ColorGrade, is Dehaze, is Portrait, is Bloom, is Halation, is Denoise -> {}
    }
}

@Composable
private fun Hint(text: String) = Text(text, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun AutoButton(onClick: () -> Unit) = Btn95(onClick, Modifier.padding(horizontal = 8.dp)) { Icon(Icons.Outlined.AutoFixHigh, null); Text("Auto", Modifier.padding(start = 8.dp)) }

@Composable
private fun ShuffleButton(onClick: () -> Unit) = Btn95(onClick, Modifier.padding(horizontal = 8.dp)) { Icon(Icons.Outlined.Shuffle, null); Text("Shuffle texture", Modifier.padding(start = 8.dp)) }

@Composable
private fun StrokeOptions(s: ToolState, paint: String?, erase: String?, strokes: List<Stroke>, onChange: (List<Stroke>) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (paint != null && erase != null) Box(Modifier.weight(1f)) { Chips(listOf(false, true), s.erase, { if (it) erase else paint }) { s.erase = it } }
        else Spacer(Modifier.weight(1f))
        Btn95({ onChange(strokes.dropLast(1)) }, enabled = strokes.isNotEmpty()) { Text("Undo stroke") }
    }
    LabelledSlider("Brush size", s.brushSize, 0f, 100f) { s.brushSize = it }
}

@Composable
private fun SelectiveOptions(model: EditorModel, op: Selective, s: ToolState) {
    val p = op.points.getOrNull(s.selected)
    if (p == null) { Hint("Tap a part of the photo to adjust it."); return }
    fun set(q: ControlPoint, drag: Boolean) = model.update(op.copy(points = op.points.replaced(s.selected, q)), drag)
    val done: () -> Unit = { model.active?.let { model.update(it) } }
    LabelledSlider("Brightness", p.brightness, -100f, 100f, done) { set(p.copy(brightness = it), true) }
    LabelledSlider("Contrast", p.contrast, -100f, 100f, done) { set(p.copy(contrast = it), true) }
    LabelledSlider("Saturation", p.saturation, -100f, 100f, done) { set(p.copy(saturation = it), true) }
    LabelledSlider("Area", p.radius, 3f, 100f, done) { set(p.copy(radius = it), true) }
    Btn95({ model.update(op.copy(points = op.points - p)); s.selected = 0 }, Modifier.padding(horizontal = 8.dp)) { Text("Remove point") }
}

@Composable
private fun ColorPopOptions(model: EditorModel, op: ColorPop, s: ToolState) {
    Hint(if (op.colors.isEmpty()) "Choose the colour to keep, or tap it on the photo." else "Add more colours, or tap one to take it off.")
    ScrollRow {
        for (n in NamedColor.entries) {
            val c = n.pick()
            Choice95(n.label, c in op.colors, Color(n.swatch)) { model.update(op.copy(colors = if (c in op.colors) op.colors - c else op.colors + c)) }
        }
        // Colours picked from the photo.
        val named = NamedColor.entries.map { it.pick() }
        for (c in op.colors.filter { it !in named }) Choice95("Picked", true, Color(c.swatch)) { model.update(op.copy(colors = op.colors - c)) }
    }
    ScrollRow {
        listOf("Tap to pick", "Paint to keep", "Paint to remove").forEachIndexed { i, t -> Choice95(t, s.popMode == i) { s.popMode = i } }
        Choice95("Swap", op.invert) { model.update(op.copy(invert = !op.invert)) }
        Choice95("Show mask", op.showMask) { model.update(op.copy(showMask = !op.showMask)) }
    }
    if (s.popMode > 0) StrokeOptions(s, null, null, op.strokes) { model.update(op.copy(strokes = it)) }
}

private class RetroStamp(val text: String, val color: Long, val label: Boolean = false)

private fun retroStamps(): List<RetroStamp> {
    val now = java.time.LocalDate.now()
    val date = "'%02d %d %d".format(now.year % 100, now.monthValue, now.dayOfMonth)
    return listOf(
        RetroStamp(date, 0xFFFF8A2B), RetroStamp("● REC", 0xFFFF3B30), RetroStamp("PLAY ▶", 0xFFFFFFFF), RetroStamp("SP 0:00:12", 0xFFFFFFFF),
        RetroStamp("HELLO.EXE", 0xFFFFFFFF, true), RetroStamp("LOADING...", 0xFFF0B63F, true), RetroStamp("GAME OVER", 0xFFFF4FA0), RetroStamp("NEW!", 0xFFFFE04A),
        RetroStamp("INSERT COIN", 0xFF6BF0E0), RetroStamp("NAIROBI", 0xFFFFFFFF, true), RetroStamp("★ 100% ★", 0xFFFFE04A), RetroStamp("404", 0xFFFF3B30, true),
    )
}

@Composable
private fun BackgroundOptions(model: EditorModel, op: Background, s: ToolState) {
    val pick = photoPicker { uri -> model.addAsset(uri) { id -> (model.active as? Background)?.let { model.update(it.copy(mode = BackgroundMode.PHOTO, assetId = id)) } } }
    Chips(BackgroundMode.entries, op.mode, { it.label }) { if (it == BackgroundMode.PHOTO) pick() else model.update(op.copy(mode = it)) }
    if (op.mode == BackgroundMode.COLOR) Swatches(op.color) { model.update(op.copy(color = it)) }
    StrokeOptions(s, "Keep", "Remove", op.strokes) { model.update(op.copy(strokes = it)) }
}

private val spots = listOf(0f to 0f, -.28f to -.25f, .28f to .25f, .28f to -.25f, -.28f to .25f, 0f to -.3f, 0f to .3f, -.3f to 0f, .3f to 0f)

@Composable
private fun LayerOptions(model: EditorModel, op: Layers, s: ToolState) {
    var typing by remember { mutableStateOf(model.layerPrompt == "text") }
    var editText by remember { mutableStateOf(false) }
    var stickerTray by remember { mutableStateOf(model.layerPrompt == "sticker") }
    var stampSheet by remember { mutableStateOf(model.layerPrompt == "stamp") }
    LaunchedEffect(Unit) { model.layerPrompt = null }
    fun add(l: Layer) {
        val now = model.active as? Layers ?: return
        s.selected = now.layers.size
        model.update(now.copy(layers = now.layers + l))
    }
    if (stickerTray) {
        // Each new sticker lands a little away from the last, so that none hides another.
        fun stick(c: LayerContent, width: Float) {
            val n = (model.active as? Layers)?.layers?.size ?: 0
            add(Layer(c, x = .5f + spots[n % spots.size].first, y = .5f + spots[n % spots.size].second, width = width))
        }
        StickerTray(model, { stick(StickerContent(it), .3f * model.stickers.shape(it)) }, { stick(TextContent(it), .22f) }) { stickerTray = false }
        return
    }
    val pick = photoPicker { uri -> model.addAsset(uri) { add(Layer(PhotoContent(it), width = .6f)) } }
    ScrollRow {
        Btn95(pick) { Text("Add photo") }
        Btn95({ typing = true }) { Text("Add text") }
        Btn95({ stickerTray = true }) { Text("Add sticker") }
        Btn95({ stampSheet = true }) { Text("Add stamp") }
    }
    val l = op.layers.getOrNull(s.selected)
    if (l == null) Hint("Add a layer, then drag to move it. Pinch and twist to resize and turn it.")
    else {
        fun set(n: Layer, drag: Boolean = false) = model.update(op.copy(layers = op.layers.replaced(s.selected, n)), drag)
        if (op.layers.size > 1) Chips(op.layers.indices.toList(), s.selected, { i ->
            when (val c = op.layers[i].content) { is TextContent -> c.text.take(12); is PhotoContent -> "Photo ${i + 1}"; is StickerContent -> model.stickers.label(c.id) }
        }) { s.selected = it }
        val done: () -> Unit = { model.active?.let { model.update(it) } }
        LabelledSlider("Opacity", l.opacity, 0f, 100f, done) { set(l.copy(opacity = it), true) }
        LabelledSlider("Size", l.width * 100, 5f, 200f, done) { set(l.copy(width = it / 100), true) }
        LabelledSlider("Turn", if (l.rotation > 180) l.rotation - 360 else if (l.rotation < -180) l.rotation + 360 else l.rotation, -180f, 180f, done) { set(l.copy(rotation = it), true) }
        Chips(BlendMode.entries, l.blend, { it.label }) { set(l.copy(blend = it)) }
        val c = l.content
        if (c is TextContent) {
            Chips(fontNames.indices.toList(), c.font, { fontNames[it] }) { set(l.copy(content = c.copy(font = it))) }
            Swatches(c.color) { set(l.copy(content = c.copy(color = it))) }
        }
        ScrollRow {
            if (c is TextContent) {
                Btn95({ editText = true }) { Text("Edit text") }
                Btn95({ set(l.copy(content = c.copy(background = !c.background))) }) { Text(if (c.background) "No label" else "Label") }
            }
            Btn95({
                val i = s.selected
                s.selected = i + 1
                model.update(op.copy(layers = op.layers.replaced(i, op.layers[i + 1]).replaced(i + 1, l)))
            }, enabled = s.selected < op.layers.lastIndex) { Text("Bring forward") }
            Btn95({ val i = s.selected; s.selected = max(0, i - 1); model.update(op.copy(layers = op.layers.filterIndexed { j, _ -> j != i })) }) { Text("Delete") }
        }
        if (editText && c is TextContent) TextDialog("Edit text", c.text, "Done", { editText = false }) { set(l.copy(content = c.copy(text = it))) }
    }
    if (typing) TextDialog("Add text", "", "Add", { typing = false }) { add(Layer(TextContent(it, font = 1), width = .6f)) }
    if (stampSheet) Dialog95("Retro stamps", { stampSheet = false }, { Btn95({ stampSheet = false }) { Text("Close") } }) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            for (t in remember { retroStamps() }) Btn95({
                stampSheet = false
                add(Layer(TextContent(t.text, t.color.toInt(), PIXEL_FONT, t.label), x = .7f, y = .88f, width = .42f))
            }, Modifier.fillMaxWidth()) { Text(t.text) }
        }
    }
}

@Composable
private fun CurveOptions(model: EditorModel, op: Curves, s: ToolState) {
    val base = model.baseImage
    var bars by remember { mutableStateOf(true) }
    val levels by produceState<List<FloatArray>?>(null, base) { value = base?.let { withContext(Dispatchers.Default) { histogram(it) } } }
    val thumbs by produceState(emptyList<ImageBitmap>(), base) {
        value = base?.let { withContext(Dispatchers.Default) {
            val small = it.fittedTo(200)
            val r = Renderer()
            curvePresets.map { p -> r.apply(small, p.curves).toBitmap().asImageBitmap() }
        } } ?: emptyList()
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), Arrangement.spacedBy(6.dp)) {
        listOf("Channel", "Presets", "Masking").forEachIndexed { i, t ->
            Btn95({ s.curveTab = i }, Modifier.weight(1f).semantics { this.selected = s.curveTab == i }, on = s.curveTab == i) { Text(t) }
        }
        IconBtn95(Icons.Outlined.BarChart, if (bars) "Hide histogram" else "Show histogram", { bars = !bars }, primary = bars)
    }
    if (s.curveTab == 2) {
        Hint("Paint where the curve should show. Or erase first, to leave those parts as they were.")
        StrokeOptions(s, "Paint", "Erase", op.strokes) { model.update(op.copy(strokes = it)) }
        return
    }
    if (s.curveTab == 1) LazyRow(Modifier.testTag("curve presets"), contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(curvePresets) { i, p ->
            val on = op.copy(strokes = emptyList()) == p.curves
            Column(Modifier.width(76.dp).selectable(on, role = Role.Button) { model.update(p.curves.copy(strokes = op.strokes)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(76.dp).bevel(!on, if (on) Gold else Sand).padding(if (on) 6.dp else 4.dp)) {
                    thumbs.getOrNull(i)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                }
                Text(p.name, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
    CurveEditor(op, s.curveTab == 0, levels.takeIf { bars }) { o, dragging -> model.update(o, dragging) }
}

private val curveTints = listOf(Color.White, Color(0xFFFF6B5E), Color(0xFF6FD97A), Color(0xFF6FA8FF))

/** How much of the photo lies at each brightness, drawn behind the curve. */
private fun DrawScope.drawLevels(levels: List<FloatArray>, channel: Int) {
    for (c in if (channel == 0) listOf(1, 2, 3, 0) else listOf(channel)) {
        val shape = Path().apply {
            moveTo(0f, size.height)
            levels[c].forEachIndexed { i, v -> lineTo(size.width * i / 255, size.height * (1 - v * .92f)) }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(shape, curveTints[c].copy(alpha = if (c == 0) .22f else .32f))
    }
}

/** With [chooser] the channel buttons show. Without it, the curve shown is the one for all channels. */
@Composable
private fun CurveEditor(op: Curves, chooser: Boolean, levels: List<FloatArray>?, onChange: (Curves, Boolean) -> Unit) {
    var channel by remember { mutableIntStateOf(0) }
    if (!chooser) channel = 0
    var selected by remember { mutableIntStateOf(-1) }
    val now by rememberUpdatedState(op)
    val change by rememberUpdatedState(onChange)
    fun pts(o: Curves) = listOf(o.rgb, o.red, o.green, o.blue)[channel]
    fun with(o: Curves, p: List<CurvePoint>) = when (channel) { 0 -> o.copy(rgb = p); 1 -> o.copy(red = p); 2 -> o.copy(green = p); else -> o.copy(blue = p) }
    val tints = curveTints
    if (chooser) Chips(listOf(0, 1, 2, 3), channel, { listOf("All", "Red", "Green", "Blue")[it] }) { channel = it; selected = -1 }

    fun near(o: Offset, w: Float, h: Float) = pts(now).indices.minByOrNull { hypot(pts(now)[it].x * w - o.x, (1 - pts(now)[it].y) * h - o.y) }
        ?.takeIf { hypot(pts(now)[it].x * w - o.x, (1 - pts(now)[it].y) * h - o.y) < 90f }
    /** Selects the point under the finger, or adds one there. */
    fun grab(o: Offset, w: Float, h: Float) {
        val hit = near(o, w, h)
        if (hit != null) { selected = hit; return }
        if (pts(now).size >= 10) return
        val n = CurvePoint((o.x / w).coerceIn(.02f, .98f), (1 - o.y / h).coerceIn(0f, 1f))
        val list = (pts(now) + n).sortedBy { it.x }
        selected = list.indexOf(n)
        change(with(now, list), true)
    }
    Canvas(
        Modifier.fillMaxWidth().height(if (chooser) 160.dp else 130.dp).padding(horizontal = 20.dp, vertical = 6.dp).bevel(false, Color(0xFF26231F)).padding(8.dp)
            .semantics { contentDescription = "Curve. Tap to add a point and drag to move it." }
            .pointerInput(channel) { detectTapGestures { grab(it, size.width.toFloat(), size.height.toFloat()); change(now, false) } }
            .pointerInput(channel) {
                detectDragGestures({ grab(it, size.width.toFloat(), size.height.toFloat()) }, { change(now, false) }, { change(now, false) }) { e, _ ->
                    e.consume()
                    val list = pts(now)
                    val i = selected
                    if (i in list.indices) {
                        // A point stays between its neighbours, and the end points stay at the edges' side.
                        val lo = if (i == 0) 0f else list[i - 1].x + .02f
                        val hi = if (i == list.lastIndex) 1f else list[i + 1].x - .02f
                        val q = CurvePoint((e.position.x / size.width).coerceIn(lo, max(lo, hi)), (1 - e.position.y / size.height).coerceIn(0f, 1f))
                        change(with(now, list.replaced(i, q)), true)
                    }
                }
            },
    ) {
        if (levels != null) drawLevels(levels, channel)
        for (i in 0..4) {
            drawLine(Color(0x30FFFFFF), Offset(size.width * i / 4, 0f), Offset(size.width * i / 4, size.height))
            drawLine(Color(0x30FFFFFF), Offset(0f, size.height * i / 4), Offset(size.width, size.height * i / 4))
        }
        fun trace(p: List<CurvePoint>, c: Color, width: Float) = drawPath(
            Path().apply { curveLut(p).forEachIndexed { i, v -> val x = size.width * i / 255; val y = size.height * (1 - v); if (i == 0) moveTo(x, y) else lineTo(x, y) } },
            c, style = Outline(width),
        )
        // The single-colour curves show faintly behind the main one when they do something.
        if (channel == 0) listOf(op.red, op.green, op.blue).forEachIndexed { i, p -> if (p != straightCurve) trace(p, tints[i + 1].copy(alpha = .8f), 1.5.dp.toPx()) }
        trace(pts(op), tints[channel], 2.dp.toPx())
        pts(op).forEachIndexed { i, p -> drawCircle(if (i == selected) Gold else tints[channel], 7.dp.toPx(), Offset(p.x * size.width, (1 - p.y) * size.height)) }
    }
    if (chooser) Row(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(6.dp)) {
        Btn95({ change(with(now, pts(now).filterIndexed { i, _ -> i != selected }), false); selected = -1 }, enabled = selected in 1 until pts(op).lastIndex) { Text("Remove point") }
        Btn95({ change(Curves(strokes = now.strokes), false); selected = -1 }) { Text("Reset") }
    }
}
