package com.bismarkkoima.nubia

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import android.provider.OpenableColumns
import com.bismarkkoima.nubia.core.Assets
import com.bismarkkoima.nubia.core.EditOp
import com.bismarkkoima.nubia.core.Image
import com.bismarkkoima.nubia.core.Lut3D
import com.bismarkkoima.nubia.core.Preset
import com.bismarkkoima.nubia.core.PresetCodec
import com.bismarkkoima.nubia.core.TextContent
import com.bismarkkoima.nubia.core.luma
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.serialization.builtins.ListSerializer

const val PREVIEW_SIDE = 1280
const val EXPORT_SIDE = 4096

fun Image.toBitmap(): Bitmap = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)

fun Bitmap.toImage(): Image = Image(width, height).also { getPixels(it.px, 0, width, 0, 0, width, height) }

/** Tests on a computer set this, because Android's decoder exists only on a phone. */
internal var decodeForTest: ((Uri, Int) -> Image)? = null

/** Decodes with the photo's rotation applied, scaled down so the long side is at most [side]. */
fun decode(context: Context, uri: Uri, side: Int): Image {
    decodeForTest?.let { return it(uri, side) }
    val source = if (uri.scheme == "file") ImageDecoder.createSource(File(uri.path!!)) else ImageDecoder.createSource(context.contentResolver, uri)
    val bmp = ImageDecoder.decodeBitmap(source) { d, info, _ ->
        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        d.isMutableRequired = false
        val long = max(info.size.width, info.size.height)
        if (long > side) {
            val k = side.toFloat() / long
            d.setTargetSize(max(1, (info.size.width * k).roundToInt()), max(1, (info.size.height * k).roundToInt()))
        }
    }
    val argb = if (bmp.config == Bitmap.Config.ARGB_8888) bmp else bmp.copy(Bitmap.Config.ARGB_8888, false)
    return argb.toImage().also { argb.recycle(); if (argb !== bmp) bmp.recycle() }
}

/** The app's own storage: the photo being edited, its steps, layer photos and saved looks. */
class Store(private val context: Context) {
    private val session = File(context.filesDir, "session").apply { mkdirs() }
    private val assetDir = File(session, "assets").apply { mkdirs() }
    private val photo = File(session, "photo")
    private val steps = File(session, "steps.json")
    private val looks = File(context.filesDir, "looks.json")
    private val opList = ListSerializer(EditOp.serializer())
    private val lookList = ListSerializer(Preset.serializer())

    fun hasSession() = photo.exists()

    /** Copies the photo in, so that editing goes on even if the original moves. */
    fun begin(uri: Uri): Image {
        val tmp = File(session, "incoming")
        copy(uri, tmp)
        return begin(tmp)
    }

    fun begin(image: Image): Image {
        val tmp = File(session, "incoming")
        write(image, tmp, png = image.hasTransparency())
        return begin(tmp)
    }

    private fun begin(tmp: File): Image {
        val img = try { decode(context, Uri.fromFile(tmp), PREVIEW_SIDE) } catch (e: IOException) { tmp.delete(); throw e }
        // The new photo has decoded, so the old session can go.
        steps.delete()
        assetDir.listFiles()?.forEach { it.delete() }
        if (!tmp.renameTo(photo)) throw IOException("Could not store the photo")
        return img
    }

    fun source(side: Int): Image = decode(context, Uri.fromFile(photo), side)

    fun saveSteps(ops: List<EditOp>) = replace(steps, PresetCodec.json.encodeToString(opList, ops))

    fun loadSteps(): List<EditOp> =
        runCatching { PresetCodec.json.decodeFromString(opList, steps.readText()) }.getOrDefault(emptyList())

    fun addAsset(uri: Uri): String {
        val id = UUID.randomUUID().toString()
        val f = File(assetDir, id)
        copy(uri, f)
        try { decode(context, Uri.fromFile(f), 64) } catch (e: IOException) { f.delete(); throw e }
        return id
    }

    fun asset(id: String, side: Int): Image? {
        val f = File(assetDir, id)
        return if (f.parentFile == assetDir && f.exists()) runCatching { decode(context, Uri.fromFile(f), side) }.getOrNull() else null
    }

    private val lutDir = File(context.filesDir, "luts").apply { mkdirs() }

    /** The names of saved .cube tables, which are also their ids. */
    fun luts(): List<String> = lutDir.list()?.sorted().orEmpty()

    fun lut(id: String): Lut3D? {
        val f = File(lutDir, id)
        return if (id.isNotEmpty() && f.parentFile == lutDir && f.isFile) Lut3D.parse(f.readText()) else null
    }

    /** Saves a .cube file and returns its id, or null when Nubia cannot use it. */
    fun importLut(uri: Uri): String? {
        val text = readText(uri, Lut3D.MAX_FILE) ?: return null
        if (Lut3D.parse(text) == null) return null
        val shown = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: uri.lastPathSegment
        val name = shown.orEmpty().substringBeforeLast('.').filter { it.isLetterOrDigit() || it in " -_" }.trim().take(40).ifEmpty { "LUT" }
        val id = generateSequence(1) { it + 1 }.map { if (it == 1) name else "$name $it" }.first { !File(lutDir, it).exists() }
        replace(File(lutDir, id), text)
        return id
    }

    private val starred = File(context.filesDir, "starred-stickers.txt")

    fun loadStarred(): Set<String> = runCatching { starred.readLines().filter { it.isNotBlank() }.toSet() }.getOrDefault(emptySet())

    fun saveStarred(ids: Set<String>) = replace(starred, ids.joinToString("\n"))

    fun loadLooks(): List<Preset> =
        runCatching { PresetCodec.json.decodeFromString(lookList, looks.readText()) }.getOrDefault(emptyList())

    fun saveLooks(list: List<Preset>) = replace(looks, PresetCodec.json.encodeToString(lookList, list))

    private fun replace(f: File, text: String) {
        val tmp = File(f.path + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(f)) throw IOException("Could not save ${f.name}")
    }

    private fun copy(uri: Uri, to: File) {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Could not open the photo")
        input.use { i -> to.outputStream().use { i.copyTo(it) } }
    }

    private fun write(image: Image, f: File, png: Boolean) = f.outputStream().use { image.compress(it, png) }

    /** Saves to Pictures/Nubia and returns the new photo's address. */
    fun toGallery(image: Image, png: Boolean): Uri {
        val r = context.contentResolver
        val ext = if (png) "png" else "jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Nubia_${System.currentTimeMillis()}.$ext")
            put(MediaStore.Images.Media.MIME_TYPE, if (png) "image/png" else "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Nubia")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: throw IOException("The gallery refused the photo")
        try {
            (r.openOutputStream(uri) ?: throw IOException("The gallery refused the photo")).use { image.compress(it, png) }
            r.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (e: Throwable) {
            r.delete(uri, null, null)
            throw e
        }
        return uri
    }

    private fun shareFile(name: String): File {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 86_400_000 }?.forEach { it.delete() }
        return File(dir, name)
    }

    fun shareImage(image: Image, png: Boolean): Intent {
        val f = shareFile("Nubia_${System.currentTimeMillis()}.${if (png) "png" else "jpg"}")
        write(image, f, png)
        return share(f, if (png) "image/png" else "image/jpeg")
    }

    fun shareLook(p: Preset): Intent {
        val safe = p.name.filter { it.isLetterOrDigit() || it == ' ' || it == '-' }.trim().ifEmpty { "look" }
        val f = shareFile("$safe.nubia.json")
        f.writeText(PresetCodec.toJson(p))
        return share(f, "application/json")
    }

    private fun share(f: File, type: String): Intent {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = android.content.ClipData.newRawUri(null, uri)
        return Intent.createChooser(send, null)
    }

    /** Reads a look from a preset file or from a picture of its QR code. */
    fun importLook(uri: Uri): Preset? {
        if (context.contentResolver.getType(uri)?.startsWith("image/") == true) {
            val img = decode(context, uri, 1600)
            return readQr(img)?.let(PresetCodec::parse)
        }
        return readText(uri, 64 * 1024)?.let(PresetCodec::parse)
    }

    /** Null when the file is longer than [limit] bytes. */
    private fun readText(uri: Uri, limit: Int): String? {
        val out = java.io.ByteArrayOutputStream()
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Could not open the file")
        input.use { i ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val r = i.read(buf)
                if (r < 0) break
                out.write(buf, 0, r)
                if (out.size() > limit) return null
            }
        }
        return out.toString("UTF-8")
    }
}

private fun Image.compress(out: java.io.OutputStream, png: Boolean) {
    // JPEG has no transparency, so put clear areas on white.
    val b = if (!png && hasTransparency()) {
        val flat = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val top = toBitmap()
        Canvas(flat).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(top, 0f, 0f, null) }
        top.recycle()
        flat
    } else toBitmap()
    val ok = b.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 95, out)
    b.recycle()
    if (!ok) throw IOException("Could not write the photo")
}

/** The look's code as a QR picture, or null when it has too many steps to fit. */
fun writeQr(p: Preset, size: Int = 900): Image? = runCatching {
    val m = QRCodeWriter().encode(PresetCodec.toCode(p), BarcodeFormat.QR_CODE, size, size)
    Image(m.width, m.height, IntArray(m.width * m.height) { if (m[it % m.width, it / m.width]) 0xFF000000.toInt() else -1 })
}.getOrNull()

/** The reader misses some good codes at some sizes, so it gets a few tries. */
fun readQr(img: Image): String? {
    fun attempt(i: Image, hint: DecodeHintType): String? = runCatching {
        QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(i.w, i.h, i.px))), mapOf(hint to true)).text
    }.getOrNull()
    attempt(img, DecodeHintType.TRY_HARDER)?.let { return it }
    for (side in intArrayOf(1000, 700, 480)) if (side < img.maxSide) attempt(img.fittedTo(side), DecodeHintType.TRY_HARDER)?.let { return it }
    return attempt(img, DecodeHintType.PURE_BARCODE)
}

val fontNames = listOf("Sans", "Bold", "Serif", "Mono", "Script", "Condensed", "Pixel")
const val PIXEL_FONT = 6

private fun typeface(i: Int): Typeface = when (i) {
    1 -> Typeface.create("sans-serif", Typeface.BOLD)
    2 -> Typeface.create("serif", Typeface.NORMAL)
    3 -> Typeface.MONOSPACE
    4 -> Typeface.create("cursive", Typeface.NORMAL)
    5 -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
    else -> Typeface.create("sans-serif", Typeface.NORMAL)
}

class AndroidAssets(private val context: Context, private val store: Store) : Assets {
    private val pixel by lazy { ResourcesCompat.getFont(context, R.font.vt323) ?: Typeface.MONOSPACE }
    @Volatile private var lastLut: Pair<String, Lut3D>? = null

    override fun lut(id: String): Lut3D? =
        lastLut?.takeIf { it.first == id }?.second ?: store.lut(id)?.also { lastLut = id to it }

    private val cache = object : LruCache<String, Image>(48 * 1024) {
        override fun sizeOf(key: String, value: Image) = value.px.size / 256
    }

    fun clear() = cache.evictAll()

    override fun photo(id: String, side: Int): Image? {
        if (side > PREVIEW_SIDE) return store.asset(id, side)
        return cache.get(id) ?: store.asset(id, PREVIEW_SIDE)?.also { cache.put(id, it) }
    }

    val stickers by lazy { StickerBook(context) }

    override fun sticker(id: String): Image? =
        cache.get("sticker:$id") ?: stickers.picture(id)?.toImage()?.also { cache.put("sticker:$id", it) }

    override fun text(content: TextContent, width: Int): Image? {
        val text = content.text.take(500)
        if (text.isBlank()) return null
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        paint.typeface = if (content.font == PIXEL_FONT) pixel else typeface(content.font)
        paint.color = content.color or 0xFF000000.toInt()
        paint.textSize = 100f
        fun widest() = text.lines().maxOf { paint.measureText(it) }.coerceAtLeast(1f)
        // The padding is a share of the text size, so both scale together to the asked width.
        val pad = .3f
        paint.textSize = (100f * width / (widest() + 2 * pad * 100f)).coerceIn(4f, 2000f)
        val p = paint.textSize * pad
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, ceil(widest()).toInt() + 1)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(true).build()
        val h = (layout.height + p).roundToInt().coerceIn(1, 8192)
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(1), h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (content.background) {
            val c = content.color
            val bright = luma(((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f) > .5f
            val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (bright) 0xE0151515.toInt() else 0xE8FFFFFF.toInt() }
            canvas.drawRoundRect(0f, 0f, bmp.width.toFloat(), h.toFloat(), p, p, back)
        }
        canvas.translate((bmp.width - layout.width) / 2f, p / 2)
        layout.draw(canvas)
        return bmp.toImage().also { bmp.recycle() }
    }
}
