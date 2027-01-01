package com.bismarkkoima.nubia

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bismarkkoima.nubia.core.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class Screen { HOME, EDITOR, COLLAGE }

private const val DRAG_SIDE = 640

class EditorModel(app: Application) : AndroidViewModel(app) {
    val store = Store(app)
    private val assets = AndroidAssets(app, store)
    private val renderer = Renderer(assets)
    private val saving = Mutex()

    var screen by mutableStateOf(Screen.HOME)
    var busy by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)
    var canResume by mutableStateOf(store.hasSession())
        private set
    var luts by mutableStateOf(emptyList<String>())
        private set
    fun star(id: String) {
        starred = if (id in starred) starred - id else starred + id
        val now = starred
        viewModelScope.launch(Dispatchers.IO) { saving.withLock { runCatching { store.saveStarred(now) } } }
    }

    /** What the layers tool should ask for as it opens: text, a sticker or a stamp. */
    var layerPrompt by mutableStateOf<String?>(null)
    val stickers get() = assets.stickers
    var starred by mutableStateOf(store.loadStarred())
        private set
    var looks by mutableStateOf(emptyList<Preset>())
        private set

    // The photo being edited.
    private var source: Image? = null
    private var base by mutableStateOf<Image?>(null)
    private var baseSmall: Image? = null
    var before by mutableStateOf<ImageBitmap?>(null)
        private set
    var shown by mutableStateOf<ImageBitmap?>(null)
        private set
    var ops by mutableStateOf(emptyList<EditOp>())
        private set
    private var past = emptyList<List<EditOp>>()
    private var future = emptyList<List<EditOp>>()
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    /** The step open in a tool, not yet applied. */
    var active by mutableStateOf<EditOp?>(null)
        private set
    private var editing: Int? = null
    private var rebuildJob: Job? = null

    var lookThumbs by mutableStateOf(emptyMap<Preset, ImageBitmap>())
        private set
    var chosenLook by mutableStateOf<Preset?>(null)
        private set

    /** True while a step that takes more than a moment is being drawn. */
    var drawing by mutableStateOf(false)
        private set

    private class Draw(val image: Image, val op: EditOp?, val generation: Int)
    private val draws = Channel<Draw>(Channel.CONFLATED)
    @Volatile private var generation = 0

    init {
        viewModelScope.launch(Dispatchers.IO) { val l = store.loadLooks(); val t = store.luts(); withContext(Dispatchers.Main) { looks = l; luts = t } }
        viewModelScope.launch(Dispatchers.Default) {
            for (d in draws) {
                if (d.generation != generation) continue
                val slow = d.op is Erase || d.op is Expand
                try {
                    if (slow) withContext(Dispatchers.Main) { drawing = true }
                    val bmp = (if (d.op == null) d.image else renderer.apply(d.image, d.op)).toBitmap().asImageBitmap()
                    withContext(Dispatchers.Main) { if (d.generation == generation) shown = bmp }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    report("Could not draw the preview", e)
                } finally {
                    if (slow) withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main) { drawing = false }
                }
            }
        }
    }

    private suspend fun report(what: String, e: Throwable) {
        Log.e("Nubia", what, e)
        withContext(Dispatchers.Main) {
            message = if (e is OutOfMemoryError) "$what: the phone ran out of memory" else what
        }
    }

    /** Runs one slow job at a time behind a progress message. */
    private fun work(label: String, failure: String, block: suspend () -> Unit) {
        if (busy != null) return
        busy = label
        viewModelScope.launch(Dispatchers.Default) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                report(failure, e)
            } finally {
                withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main) { busy = null }
            }
        }
    }

    fun open(uri: Uri) = work("Opening photo", "Could not open that photo") { start(withLockSaving { store.begin(uri) }, emptyList()) }

    fun open(image: Image) = work("Opening photo", "Could not open that photo") { start(withLockSaving { store.begin(image) }, emptyList()) }

    fun resume() {
        if (source != null) { screen = Screen.EDITOR; return }
        work("Opening photo", "Could not reopen the last photo") { start(store.source(PREVIEW_SIDE), store.loadSteps()) }
    }

    private suspend fun <T> withLockSaving(block: () -> T): T = saving.withLock { withContext(Dispatchers.IO) { block() } }

    private suspend fun start(img: Image, steps: List<EditOp>) {
        assets.clear()
        val bmp = img.toBitmap().asImageBitmap()
        withContext(Dispatchers.Main) {
            generation++
            source = img
            before = bmp
            shown = bmp
            active = null
            editing = null
            chosenLook = null
            lookThumbs = emptyMap()
            past = emptyList()
            future = emptyList()
            ops = steps
            canResume = true
            updateHistory()
            screen = Screen.EDITOR
            rebuild()
        }
    }

    private fun updateHistory() { canUndo = past.isNotEmpty(); canRedo = future.isNotEmpty() }

    /** Renders all applied steps again from the original, up to [until]. */
    private fun rebuild(until: Int = ops.size, then: () -> Unit = {}) {
        val src = source ?: return
        val steps = ops.take(until)
        val gen = ++generation
        rebuildJob?.cancel()
        rebuildJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                var img = src
                for (op in steps) { if (gen != generation) return@launch; img = renderer.apply(img, op) }
                val small = img.fittedTo(DRAG_SIDE)
                val bmp = img.toBitmap().asImageBitmap()
                withContext(Dispatchers.Main) {
                    if (gen != generation) return@withContext
                    base = img
                    baseSmall = small
                    if (active == null) shown = bmp
                    then()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                report("Could not render the photo", e)
            }
        }
    }

    private fun change(newOps: List<EditOp>) {
        past = (past + listOf(ops)).takeLast(100)
        future = emptyList()
        setSteps(newOps)
    }

    private fun setSteps(newOps: List<EditOp>) {
        ops = newOps
        updateHistory()
        rebuild()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                saving.withLock { if (ops === newOps) store.saveSteps(newOps) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                report("Could not save your progress", e)
            }
        }
    }

    fun undo() {
        val last = past.lastOrNull() ?: return
        future = future + listOf(ops)
        past = past.dropLast(1)
        chosenLook = null
        setSteps(last)
    }

    fun redo() {
        val next = future.lastOrNull() ?: return
        past = past + listOf(ops)
        future = future.dropLast(1)
        chosenLook = null
        setSteps(next)
    }

    fun removeStep(i: Int) { chosenLook = null; change(ops.filterIndexed { j, _ -> j != i }) }

    fun openTool(op: EditOp) {
        chosenLook = null
        active = op
        editing = null
        update(op)
        if (op is Background && op.mask == null) findSubject()
    }

    /** Opens an applied step again. The photo shows only the steps before it until the tool closes. */
    fun editStep(i: Int) {
        val op = ops.getOrNull(i) ?: return
        chosenLook = null
        editing = i
        active = op
        rebuild(i) { update(op) }
    }

    /** Shows [op] on the photo. While a finger is down, a smaller and faster preview is drawn. */
    fun update(op: EditOp, dragging: Boolean = false) {
        if (active == null) return
        active = op
        val img = (if (dragging) baseSmall else base) ?: return
        // Cropping needs the whole photo in view, with the box drawn on top.
        // Matching the photo is too slow to follow a finger, so a mirror image stands in until it lifts.
        val quick = if (dragging && op is Expand && op.fill == ExpandFill.SMART) op.copy(fill = ExpandFill.MIRROR) else op
        draws.trySend(Draw(img, quick.takeUnless { it is Crop }, generation))
    }

    val baseImage get() = base

    fun cancelTool() {
        if (active == null) return
        active = null
        editing = null
        rebuild()
    }

    fun applyTool() {
        val op = active?.let { if (it is ColorPop) it.copy(showMask = false) else it } ?: return
        val i = editing
        // Nothing was chosen, so there is no step to add.
        if (i == null && isEmpty(op)) { cancelTool(); return }
        active = null
        editing = null
        if (i != null) change(ops.toMutableList().also { it[i] = op }) else change(ops + op)
    }

    private fun isEmpty(op: EditOp) = when (op) {
        is ColorPop -> op.colors.isEmpty() && op.strokes.isEmpty()
        is Layers -> op.layers.isEmpty()
        is Heal -> op.strokes.isEmpty()
        is Brush -> op.strokes.isEmpty()
        is Selective -> op.points.isEmpty()
        is Background -> op.mask == null && op.strokes.isEmpty()
        is Lut -> op.id.isEmpty()
        is Erase -> op.strokes.isEmpty()
        is Expand -> op.left + op.right + op.top + op.bottom == 0f
        is HeadPose -> op.turn == 0f && op.nod == 0f && op.tilt == 0f
        else -> false
    }

    fun importLut(uri: Uri) = work("Reading LUT", "Could not read that file") {
        val id = withContext(Dispatchers.IO) { store.importLut(uri) }
        val all = withContext(Dispatchers.IO) { store.luts() }
        withContext(Dispatchers.Main) {
            luts = all
            if (id == null) message = "Nubia can use 3D .cube files up to 65 points. That file is something else."
            else (active as? Lut)?.let { update(it.copy(id = id)) }
        }
    }

    // Looks

    fun loadThumbs() {
        val img = source ?: return
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val small = img.fittedTo(180)
                for (p in builtInLooks + looks) {
                    if (source !== img) return@launch
                    if (p in lookThumbs) continue
                    val t = renderer.render(small, p.ops).toBitmap().asImageBitmap()
                    withContext(Dispatchers.Main) { if (source === img) lookThumbs = lookThumbs + (p to t) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                report("Could not draw the looks", e)
            }
        }
    }

    /** Adds a look. Trying another one straight after replaces it, and tapping it again takes it off. */
    fun toggleLook(p: Preset) {
        val current = chosenLook
        val rest = if (current != null) ops.dropLast(current.ops.size) else ops
        chosenLook = if (current == p) null else p
        change(if (current == p) rest else rest + p.ops)
    }

    fun saveLook(name: String) {
        val p = PresetCodec.fromEdit(name, ops)
        if (p == null) { message = "Add a filter or adjustment first. Crops, brushes and layers belong to one photo, so they are left out."; return }
        storeLooks(looks + p, "Saved \"${p.name}\"")
    }

    fun deleteLook(p: Preset) = storeLooks(looks - p, "Deleted \"${p.name}\"")

    private fun storeLooks(list: List<Preset>, done: String) {
        val distinct = list.distinct()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                saving.withLock { store.saveLooks(distinct) }
                withContext(Dispatchers.Main) { looks = distinct; message = done; loadThumbs() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                report("Could not save your looks", e)
            }
        }
    }

    fun importLook(uri: Uri) = work("Reading look", "Could not read that file") {
        val p = withContext(Dispatchers.IO) { store.importLook(uri) }
        withContext(Dispatchers.Main) {
            if (p == null) message = "There is no Nubia look in that file" else storeLooks(looks + p, "Added \"${p.name}\"")
        }
    }

    fun shareLook(p: Preset, launch: (Intent) -> Unit) = work("Preparing look", "Could not share that look") {
        val i = withContext(Dispatchers.IO) { store.shareLook(p) }
        withContext(Dispatchers.Main) { launch(i) }
    }

    fun shareQr(qr: Image, launch: (Intent) -> Unit) = work("Preparing code", "Could not share that code") {
        val i = withContext(Dispatchers.IO) { store.shareImage(qr, true) }
        withContext(Dispatchers.Main) { launch(i) }
    }

    /** Puts one look on many photos and saves each as a new photo. */
    fun batch(p: Preset, uris: List<Uri>) = work("Editing photos", "Could not edit those photos") {
        var failed = 0
        uris.forEachIndexed { i, uri ->
            withContext(Dispatchers.Main) { busy = "Editing photo ${i + 1} of ${uris.size}" }
            try {
                val out = renderer.render(decode(getApplication(), uri, EXPORT_SIDE), p.ops)
                store.toGallery(out, out.hasTransparency())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e("Nubia", "Batch photo failed", e)
                failed++
            }
        }
        withContext(Dispatchers.Main) {
            message = "Saved ${uris.size - failed} of ${uris.size} photos to Pictures/Nubia" + if (failed > 0) ". $failed could not be edited." else ""
        }
    }

    // Layers and background

    fun addAsset(uri: Uri, then: (String) -> Unit) = work("Adding photo", "Could not add that photo") {
        val id = withContext(Dispatchers.IO) { store.addAsset(uri) }
        withContext(Dispatchers.Main) { then(id) }
    }

    fun findSubject() {
        val img = base ?: return
        work("Finding the subject", "Could not find the subject. Paint over what you want to keep.") {
            val mask = segment(img)
            withContext(Dispatchers.Main) {
                val a = active as? Background ?: return@withContext
                if (mask.v.count { it > .5f } < mask.v.size / 200) message = "No person found. Paint over what you want to keep."
                else update(a.copy(mask = MaskData.of(mask)))
            }
        }
    }

    private suspend fun segment(img: Image): Plane {
        val options = SelfieSegmenterOptions.Builder().setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).build()
        val client = Segmentation.getClient(options)
        try {
            val result = suspendCancellableCoroutine { c ->
                client.process(InputImage.fromBitmap(img.toBitmap(), 0))
                    .addOnSuccessListener { c.resume(it) }.addOnFailureListener { c.resumeWithException(it) }
            }
            val buf = result.buffer.apply { rewind() }
            val p = Plane(result.width, result.height, FloatArray(result.width * result.height) { buf.float })
            // A mask of this size is plenty, and it keeps the saved edit small.
            val k = minOf(1f, 384f / maxOf(p.w, p.h))
            val w = maxOf(1, (p.w * k).toInt())
            val h = maxOf(1, (p.h * k).toInt())
            return Plane(w, h, FloatArray(w * h) { p.v[(it / w * p.h / h) * p.w + it % w * p.w / w] })
        } finally {
            client.close()
        }
    }

    // Export

    private fun full(limit: Int): Image {
        val steps = ops
        fun run(side: Int) = renderer.render(store.source(side), steps).fittedTo(limit)
        return try { run(EXPORT_SIDE) } catch (e: OutOfMemoryError) { Log.w("Nubia", "Exporting at a smaller size", e); run(EXPORT_SIDE / 2) }
    }

    fun save(limit: Int, png: Boolean) = work("Saving", "Could not save the photo") {
        val out = full(limit)
        withContext(Dispatchers.IO) { store.toGallery(out, png || out.hasTransparency()) }
        withContext(Dispatchers.Main) { message = "Saved to Pictures/Nubia (${out.w} × ${out.h})" }
    }

    fun share(limit: Int, png: Boolean, launch: (Intent) -> Unit) = work("Preparing photo", "Could not share the photo") {
        val out = full(limit)
        val i = withContext(Dispatchers.IO) { store.shareImage(out, png || out.hasTransparency()) }
        withContext(Dispatchers.Main) { launch(i) }
    }

    // Collage

    var collage by mutableStateOf(Collage(collageTemplates[0], sizeTemplates[1]))
        private set
    var collagePhotos by mutableStateOf(emptyList<Image?>())
        private set
    var collageShown by mutableStateOf<ImageBitmap?>(null)
        private set
    private val collageDraws = Channel<Pair<Collage, List<Image?>>>(Channel.CONFLATED).also { ch ->
        viewModelScope.launch(Dispatchers.Default) {
            for ((spec, photos) in ch) try {
                val b = renderCollage(spec, photos, 540).toBitmap().asImageBitmap()
                withContext(Dispatchers.Main) { collageShown = b }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                report("Could not draw the collage", e)
            }
        }
    }

    fun startCollage(uris: List<Uri>) = work("Loading photos", "Could not open those photos") {
        val imgs = uris.map { loadForCollage(it) }
        withContext(Dispatchers.Main) {
            collagePhotos = imgs
            val t = collageTemplates.firstOrNull { it.cells.size >= imgs.size } ?: collageTemplates.last()
            screen = Screen.COLLAGE
            updateCollage(collage.copy(template = t, views = emptyList()))
        }
    }

    private fun loadForCollage(uri: Uri) = decode(getApplication(), uri, 1600)

    fun updateCollage(c: Collage) { collage = c; collageDraws.trySend(c to collagePhotos) }

    fun setCollagePhoto(cell: Int, uri: Uri) = work("Loading photo", "Could not open that photo") {
        val img = loadForCollage(uri)
        withContext(Dispatchers.Main) {
            collagePhotos = List(maxOf(collagePhotos.size, cell + 1)) { if (it == cell) img else collagePhotos.getOrNull(it) }
            updateCollage(collage.withView(cell, CellView()))
        }
    }

    private fun collageFull() = renderCollage(collage, collagePhotos, minOf(2160, collage.size.w * 2))

    fun saveCollage() = work("Saving", "Could not save the collage") {
        val out = collageFull()
        withContext(Dispatchers.IO) { store.toGallery(out, false) }
        withContext(Dispatchers.Main) { message = "Saved to Pictures/Nubia (${out.w} × ${out.h})" }
    }

    fun editCollage() = work("Opening collage", "Could not open the collage") {
        start(withLockSaving { store.begin(collageFull()) }, emptyList())
    }
}

fun Collage.withView(i: Int, v: CellView): Collage =
    copy(views = List(maxOf(views.size, i + 1)) { if (it == i) v else views.getOrElse(it) { CellView() } })
