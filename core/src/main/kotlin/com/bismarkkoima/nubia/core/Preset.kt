package com.bismarkkoima.nubia.core

import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Preset(val name: String, val ops: List<EditOp>, val version: Int = 1)

/** Reads and writes presets as JSON files and as short codes that fit in a QR code. */
object PresetCodec {
    private const val PREFIX = "NUBIA1:"
    private const val MAX_JSON = 64 * 1024
    private const val MAX_OPS = 40
    val json = Json { ignoreUnknownKeys = true }

    /** The part of an edit that can go on another photo, or null when nothing can. */
    fun fromEdit(name: String, ops: List<EditOp>): Preset? =
        ops.filter { it.transferable }
            // Brush marks belong to one photo, so only the colour choice travels.
            .map { if (it is ColorPop) it.copy(strokes = emptyList(), showMask = false) else if (it is Curves) it.copy(strokes = emptyList()) else it }
            .filterNot { it is ColorPop && it.colors.isEmpty() }.takeIf { it.isNotEmpty() }?.let { Preset(cleanName(name), it.take(MAX_OPS)) }

    fun toJson(p: Preset): String = json.encodeToString(Preset.serializer(), p)

    fun toCode(p: Preset): String {
        val d = Deflater(9)
        d.setInput(toJson(p).toByteArray())
        d.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!d.finished()) out.write(buf, 0, d.deflate(buf))
        d.end()
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
    }

    /** Accepts either form. Presets come from other people, so anything unexpected gives null. */
    fun parse(text: String): Preset? = runCatching {
        val t = text.trim()
        val raw = if (t.startsWith(PREFIX)) inflate(Base64.getUrlDecoder().decode(t.substring(PREFIX.length))) else t
        if (raw == null || raw.length > MAX_JSON) return null
        val p = json.decodeFromString(Preset.serializer(), raw)
        if (p.version != 1 || p.ops.isEmpty() || p.ops.size > MAX_OPS || !p.ops.all { it.transferable }) return null
        p.copy(name = cleanName(p.name))
    }.getOrNull()

    private fun inflate(data: ByteArray): String? {
        val inf = Inflater()
        try {
            inf.setInput(data)
            val buf = ByteArray(MAX_JSON + 1)
            var n = 0
            while (!inf.finished() && n < buf.size) {
                val r = inf.inflate(buf, n, buf.size - n)
                if (r == 0) break
                n += r
            }
            return if (inf.finished() && n <= MAX_JSON) String(buf, 0, n) else null
        } finally {
            inf.end()
        }
    }

    private fun cleanName(s: String) = s.filter { !it.isISOControl() }.trim().take(40).ifEmpty { "My look" }
}

val builtInLooks = listOf(
    Preset("Only red", listOf(ColorPop(listOf(NamedColor.RED.pick()), boost = 15f))),
    Preset("Only yellow", listOf(ColorPop(listOf(NamedColor.YELLOW.pick()), boost = 15f))),
    Preset("Only green", listOf(ColorPop(listOf(NamedColor.GREEN.pick()), boost = 15f))),
    Preset("Only blue", listOf(ColorPop(listOf(NamedColor.BLUE.pick()), boost = 15f))),
    Preset("16 colours", listOf(Digital(DigitalStyle.SIXTEEN, 100f, 25f))),
    Preset("Tube TV", listOf(Digital(DigitalStyle.SCREEN, 80f, 40f), Tune(contrast = 10f, saturation = 15f))),
    Preset("Party flash", listOf(Flash(0))),
    Preset("Mall 2004", listOf(Flash(1, strength = 55f, crisp = 55f), Fringe(14f))),
    Preset("Bubblegum", listOf(Flash(2, strength = 55f, falloff = 35f), Bloom(35f))),
    Preset("Backstage", listOf(Flash(4, strength = 65f, falloff = 75f), Halation(40f))),
    Preset("Neon mist", listOf(Bloom(75f, 65f, 60f), Halation(50f))),
    Preset("Pop", listOf(Tune(contrast = 20f, saturation = 22f, ambiance = 25f), Details(structure = 18f))),
    Preset("Soft", listOf(Glow(amount = 35f), Tune(contrast = -10f, shadows = 15f))),
    Preset("Golden", listOf(Tune(warmth = 35f, ambiance = 20f, highlights = -15f), Glow(amount = 18f, warmth = 15f))),
    Preset("Crisp", listOf(Details(structure = 35f, sharpening = 25f), Tune(contrast = 10f))),
    Preset("Drama", listOf(Hdr(strength = 70f, saturation = -15f), Vignette(outer = -45f))),
    Preset("Coast", listOf(Film(style = 0, strength = 90f, grain = 15f))),
    Preset("Dune", listOf(Film(style = 1, strength = 90f, grain = 20f))),
    Preset("Matte", listOf(Film(style = 4, strength = 100f, grain = 20f))),
    Preset("Faded", listOf(Vintage(style = 4, strength = 90f, vignette = 20f))),
    Preset("Seventies", listOf(Retro(style = 0, strength = 80f, lightLeak = 45f, scratches = 10f, seed = 3))),
    Preset("Silver", listOf(BlackWhite(contrast = 20f, grain = 15f))),
    Preset("Noir", listOf(BlackWhite(filter = BwFilter.RED, contrast = 70f, grain = 35f, vignette = 60f))),
)
