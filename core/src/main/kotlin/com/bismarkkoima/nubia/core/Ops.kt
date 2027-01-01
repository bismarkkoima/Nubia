package com.bismarkkoima.nubia.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One step of an edit. Positions and sizes are fractions of the image, and amounts run -100..100 or 0..100,
 * so the same step gives the same look on a small preview and on the full-size export.
 */
@Serializable
sealed interface EditOp

@Serializable @SerialName("tune")
data class Tune(
    val brightness: Float = 0f, val contrast: Float = 0f, val saturation: Float = 0f, val ambiance: Float = 0f,
    val highlights: Float = 0f, val shadows: Float = 0f, val warmth: Float = 0f,
) : EditOp

@Serializable @SerialName("details")
data class Details(val structure: Float = 0f, val sharpening: Float = 0f) : EditOp

@Serializable
data class CurvePoint(val x: Float, val y: Float)

val straightCurve = listOf(CurvePoint(0f, 0f), CurvePoint(1f, 1f))

@Serializable @SerialName("curves")
data class Curves(
    val rgb: List<CurvePoint> = straightCurve, val red: List<CurvePoint> = straightCurve,
    val green: List<CurvePoint> = straightCurve, val blue: List<CurvePoint> = straightCurve,
    /** Where the curves show. Empty means the whole photo, and starting with an erasing stroke means all but the strokes. */
    val strokes: List<Stroke> = emptyList(),
) : EditOp

@Serializable @SerialName("wb")
data class WhiteBalance(val temperature: Float = 0f, val tint: Float = 0f) : EditOp

@Serializable @SerialName("crop")
data class Crop(val left: Float = 0f, val top: Float = 0f, val right: Float = 1f, val bottom: Float = 1f) : EditOp

@Serializable @SerialName("rotate")
data class Rotate(
    val quarterTurns: Int = 0, val flipH: Boolean = false, val flipV: Boolean = false, val angle: Float = 0f,
) : EditOp

@Serializable @SerialName("perspective")
data class Perspective(val vertical: Float = 0f, val horizontal: Float = 0f) : EditOp

@Serializable
data class ControlPoint(
    val x: Float, val y: Float, val radius: Float = 25f,
    val brightness: Float = 0f, val contrast: Float = 0f, val saturation: Float = 0f,
)

@Serializable @SerialName("selective")
data class Selective(val points: List<ControlPoint> = emptyList()) : EditOp

/** A finger stroke: points as x, y, x, y..., and a radius as a fraction of the long side. */
@Serializable
data class Stroke(val points: List<Float>, val size: Float, val erase: Boolean = false)

@Serializable
enum class BrushEffect(val label: String) {
    DODGE_BURN("Dodge & burn"), EXPOSURE("Exposure"), TEMPERATURE("Temperature"), SATURATION("Saturation")
}

@Serializable @SerialName("brush")
data class Brush(
    val effect: BrushEffect = BrushEffect.DODGE_BURN, val amount: Float = 40f, val strokes: List<Stroke> = emptyList(),
) : EditOp

@Serializable @SerialName("heal")
data class Heal(val strokes: List<Stroke> = emptyList()) : EditOp

@Serializable @SerialName("hdr")
data class Hdr(val strength: Float = 50f, val brightness: Float = 0f, val saturation: Float = 10f) : EditOp

@Serializable @SerialName("glow")
data class Glow(val amount: Float = 40f, val saturation: Float = 0f, val warmth: Float = 0f) : EditOp

@Serializable @SerialName("tonal")
data class TonalContrast(val high: Float = 20f, val mid: Float = 35f, val low: Float = 20f) : EditOp

@Serializable @SerialName("film")
data class Film(val style: Int = 0, val strength: Float = 80f, val grain: Float = 25f) : EditOp

@Serializable @SerialName("vintage")
data class Vintage(val style: Int = 0, val strength: Float = 80f, val vignette: Float = 30f) : EditOp

@Serializable @SerialName("retro")
data class Retro(
    val style: Int = 0, val strength: Float = 75f, val lightLeak: Float = 50f, val scratches: Float = 25f, val seed: Int = 1,
) : EditOp

@Serializable @SerialName("grunge")
data class Grunge(val style: Int = 0, val strength: Float = 60f, val texture: Float = 60f, val seed: Int = 1) : EditOp

@Serializable
enum class BwFilter(val label: String, val r: Float, val g: Float, val b: Float) {
    NEUTRAL("Neutral", .299f, .587f, .114f), RED("Red", .85f, .15f, 0f), ORANGE("Orange", .6f, .4f, 0f),
    YELLOW("Yellow", .45f, .5f, .05f), GREEN("Green", .1f, .85f, .05f), BLUE("Blue", .05f, .2f, .75f)
}

@Serializable @SerialName("bw")
data class BlackWhite(
    val filter: BwFilter = BwFilter.NEUTRAL, val brightness: Float = 0f, val contrast: Float = 10f,
    val grain: Float = 0f, val vignette: Float = 0f,
) : EditOp

@Serializable @SerialName("vignette")
data class Vignette(
    val x: Float = .5f, val y: Float = .5f, val size: Float = 50f, val outer: Float = -50f, val inner: Float = 0f,
) : EditOp

@Serializable @SerialName("lensblur")
data class LensBlur(
    val x: Float = .5f, val y: Float = .5f, val linear: Boolean = false, val angle: Float = 0f,
    val size: Float = 35f, val transition: Float = 40f, val blur: Float = 50f,
) : EditOp

@Serializable
enum class FrameStyle(val label: String) { SOLID("Solid"), ROUNDED("Rounded"), INSTANT("Instant photo"), DOUBLE("Double line"),
    STAMP("Postage stamp"), WINDOW("Desktop window") }

@Serializable @SerialName("frame")
data class Frame(val style: FrameStyle = FrameStyle.SOLID, val width: Float = 30f, val color: Int = -1) : EditOp

@Serializable
enum class CanvasFill(val label: String) { BLUR("Blurred photo"), COLOR("Colour") }

/** Pads the photo to a set shape without cropping it, for example 9:16 for a status or story. */
@Serializable @SerialName("fit")
data class FitCanvas(
    val ratio: Float = 1f, val fill: CanvasFill = CanvasFill.BLUR, val color: Int = -1, val margin: Float = 0f,
) : EditOp

@Serializable
enum class BlendMode(val label: String) {
    NORMAL("Normal"), LIGHTEN("Lighten"), DARKEN("Darken"), SCREEN("Screen"), MULTIPLY("Multiply"),
    OVERLAY("Overlay"), ADD("Add"), SUBTRACT("Subtract")
}

@Serializable
sealed interface LayerContent

@Serializable @SerialName("image")
data class PhotoContent(val assetId: String) : LayerContent

@Serializable @SerialName("text")
data class TextContent(
    val text: String, val color: Int = -1, val font: Int = 0, val background: Boolean = false,
) : LayerContent

/** One of the app's own stickers, by its name in the sticker index. */
@Serializable @SerialName("sticker")
data class StickerContent(val id: String) : LayerContent

/** [width] is the layer's width as a fraction of the canvas width. The rotation is in degrees. */
@Serializable
data class Layer(
    val content: LayerContent, val x: Float = .5f, val y: Float = .5f, val width: Float = .5f,
    val rotation: Float = 0f, val opacity: Float = 100f, val blend: BlendMode = BlendMode.NORMAL,
)

@Serializable @SerialName("layers")
data class Layers(val layers: List<Layer> = emptyList()) : EditOp

@Serializable
enum class BackgroundMode(val label: String) {
    BLUR("Blur"), GRAY("Black & white"), COLOR("Colour"), PHOTO("Photo"), TRANSPARENT("Cut out")
}

/** A small 8-bit mask, stored as base64. */
@Serializable
data class MaskData(val w: Int, val h: Int, val data: String) {
    fun toPlane(): Plane? {
        if (w !in 1..2048 || h !in 1..2048) return null
        val bytes = runCatching { java.util.Base64.getDecoder().decode(data) }.getOrNull() ?: return null
        if (bytes.size != w * h) return null
        return Plane(w, h, FloatArray(bytes.size) { (bytes[it].toInt() and 255) / 255f })
    }

    companion object {
        fun of(p: Plane) = MaskData(
            p.w, p.h, java.util.Base64.getEncoder().encodeToString(ByteArray(p.v.size) { to8(p.v[it]).toByte() }),
        )
    }
}

/** Replaces what lies outside the subject. The subject is the mask, corrected by [strokes]. */
@Serializable @SerialName("background")
data class Background(
    val mask: MaskData? = null, val strokes: List<Stroke> = emptyList(), val mode: BackgroundMode = BackgroundMode.BLUR,
    val amount: Float = 50f, val color: Int = -1, val assetId: String? = null,
) : EditOp

/** A hue to pick out, in OKLab degrees, how far to each side it reaches, and a swatch to show for it. */
@Serializable
data class PickedColor(val hue: Float, val spread: Float, val swatch: Int)

/** Keeps the picked colours and fades the rest to grey. Can also recolour what it picked. */
@Serializable @SerialName("colorpop")
data class ColorPop(
    val colors: List<PickedColor> = emptyList(), val range: Float = 50f, val softness: Float = 35f, val fade: Float = 100f,
    val boost: Float = 0f, val shift: Float = 0f, val light: Float = 0f, val dim: Float = 0f, val invert: Boolean = false,
    val strokes: List<Stroke> = emptyList(), val showMask: Boolean = false,
) : EditOp

@Serializable
data class Band(val hue: Float = 0f, val saturation: Float = 0f, val lightness: Float = 0f)

/** One [Band] for each [NamedColor], in order. */
@Serializable @SerialName("colormix")
data class ColorMix(val bands: List<Band> = List(8) { Band() }) : EditOp

@Serializable @SerialName("grade")
data class ColorGrade(
    val shadowHue: Float = 230f, val shadowAmount: Float = 0f, val midHue: Float = 60f, val midAmount: Float = 0f,
    val highHue: Float = 70f, val highAmount: Float = 0f, val balance: Float = 0f,
) : EditOp

@Serializable @SerialName("dehaze")
data class Dehaze(val amount: Float = 40f) : EditOp

@Serializable @SerialName("portrait")
data class Portrait(val smooth: Float = 40f, val light: Float = 15f, val warmth: Float = 0f) : EditOp

@Serializable
enum class DigitalStyle(val label: String) {
    PIXELS("Pixels"), SIXTEEN("16 colours"), ONE_BIT("1-bit"), HANDHELD("Handheld"), JPEG("JPEG crush"), SCREEN("Tube screen"), GLITCH("Glitch")
}

@Serializable @SerialName("digital")
data class Digital(
    val style: DigitalStyle = DigitalStyle.SIXTEEN, val amount: Float = 100f, val size: Float = 30f, val seed: Int = 1,
) : EditOp

@Serializable
enum class PatternStyle(val label: String) {
    CHECKER("Checker"), DOTS("Dots"), STRIPES("Stripes"), GRID("Grid"), BRICKS("Bricks"), WAVES("Waves"), STARS("Sparkles"), HEARTS("Hearts")
}

@Serializable @SerialName("pattern")
data class Pattern(
    val style: PatternStyle = PatternStyle.CHECKER, val scale: Float = 40f, val opacity: Float = 35f, val color: Int = -1,
    val back: Int = 0xFF1E9E8F.toInt(), val behind: Boolean = false,
) : EditOp

/** A colour table from a .cube file kept on the phone under [id]. */
@Serializable @SerialName("lut")
data class Lut(val id: String, val strength: Float = 100f) : EditOp

/** Light spreading from bright areas. [reach] is how far down from white an area still counts as bright. */
@Serializable @SerialName("bloom")
data class Bloom(val amount: Float = 55f, val size: Float = 50f, val reach: Float = 45f, val warmth: Float = 10f) : EditOp

@Serializable @SerialName("halation")
data class Halation(val amount: Float = 65f, val size: Float = 45f, val reach: Float = 45f, val amber: Float = 25f) : EditOp

/** Chromatic aberration. With [shift] the colours part along [angle] everywhere, and without it outward from the middle. */
@Serializable @SerialName("fringe")
data class Fringe(val amount: Float = 35f, val shift: Boolean = false, val angle: Float = 0f) : EditOp

@Serializable @SerialName("denoise")
data class Denoise(val smooth: Float = 50f, val color: Float = 60f, val detail: Float = 25f) : EditOp

@Serializable @SerialName("flash")
data class Flash(
    val style: Int = 0, val strength: Float = 60f, val falloff: Float = 50f, val look: Float = 85f, val crisp: Float = 35f,
    val x: Float = .5f, val y: Float = .42f,
) : EditOp

@Serializable @SerialName("erase")
data class Erase(val strokes: List<Stroke> = emptyList()) : EditOp

@Serializable
enum class ExpandFill(val label: String) { SMART("Match the photo"), MIRROR("Mirror"), COLOR("Colour") }

/** Adds room on each side. At 100 a side grows by half the photo. */
@Serializable @SerialName("expand")
data class Expand(
    val left: Float = 20f, val right: Float = 20f, val top: Float = 20f, val bottom: Float = 20f,
    val fill: ExpandFill = ExpandFill.SMART, val color: Int = -1,
) : EditOp

@Serializable @SerialName("headpose")
data class HeadPose(
    val turn: Float = 0f, val nod: Float = 0f, val tilt: Float = 0f, val size: Float = 40f, val x: Float = .5f, val y: Float = .4f,
) : EditOp

/** Whether a step makes sense on another photo, and so may be part of a preset. */
val EditOp.transferable: Boolean
    get() = when (this) {
        is Tune, is Details, is Curves, is WhiteBalance, is Hdr, is Glow, is TonalContrast, is Film, is Vintage,
        is Retro, is Grunge, is BlackWhite, is Vignette, is LensBlur, is Frame, is FitCanvas, is ColorPop, is ColorMix, is ColorGrade, is Dehaze, is Portrait,
        is Digital, is Pattern, is Bloom, is Halation, is Fringe, is Denoise, is Flash, is Expand -> true
        is Crop, is Rotate, is Perspective, is Selective, is Brush, is Heal, is Layers, is Background, is Lut, is Erase, is HeadPose -> false
    }

val EditOp.title: String
    get() = when (this) {
        is Tune -> "Tune image"
        is Details -> "Details"
        is Curves -> "Curves"
        is WhiteBalance -> "White balance"
        is Crop -> "Crop"
        is Rotate -> "Rotate"
        is Perspective -> "Perspective"
        is Selective -> "Selective"
        is Brush -> "Brush"
        is Heal -> "Healing"
        is Hdr -> "HDR"
        is Glow -> "Glow"
        is TonalContrast -> "Tonal contrast"
        is Film -> "Film"
        is Vintage -> "Vintage"
        is Retro -> "Retro"
        is Grunge -> "Grunge"
        is BlackWhite -> "Black & white"
        is Vignette -> "Vignette"
        is LensBlur -> "Lens blur"
        is Frame -> "Frame"
        is FitCanvas -> "Fit to size"
        is Layers -> "Layers"
        is Background -> "Background"
        is ColorPop -> "Colour pop"
        is ColorMix -> "Colour mixer"
        is ColorGrade -> "Colour grade"
        is Dehaze -> "Dehaze"
        is Portrait -> "Portrait"
        is Digital -> "Digital 95"
        is Pattern -> "Pattern"
        is Lut -> "LUT"
        is Bloom -> "Bloom"
        is Halation -> "Halation"
        is Fringe -> "Chromatic aberration"
        is Denoise -> "Denoise"
        is Flash -> "Flash camera"
        is Erase -> "Erase"
        is Expand -> "Expand"
        is HeadPose -> "Head pose"
    }

/** A slider: its range, its value now, and how to get the step with another value. */
class Param(val label: String, val min: Float, val max: Float, val value: Float, val set: (Float) -> EditOp)

private fun signed(label: String, v: Float, set: (Float) -> EditOp) = Param(label, -100f, 100f, v, set)
private fun amount(label: String, v: Float, set: (Float) -> EditOp) = Param(label, 0f, 100f, v, set)

fun EditOp.params(): List<Param> = when (this) {
    is Tune -> listOf(
        signed("Brightness", brightness) { copy(brightness = it) },
        signed("Contrast", contrast) { copy(contrast = it) },
        signed("Saturation", saturation) { copy(saturation = it) },
        signed("Ambiance", ambiance) { copy(ambiance = it) },
        signed("Highlights", highlights) { copy(highlights = it) },
        signed("Shadows", shadows) { copy(shadows = it) },
        signed("Warmth", warmth) { copy(warmth = it) },
    )
    is Details -> listOf(
        signed("Structure", structure) { copy(structure = it) },
        amount("Sharpening", sharpening) { copy(sharpening = it) },
    )
    is WhiteBalance -> listOf(
        signed("Temperature", temperature) { copy(temperature = it) },
        signed("Tint", tint) { copy(tint = it) },
    )
    is Rotate -> listOf(Param("Straighten", -45f, 45f, angle) { copy(angle = it) })
    is Perspective -> listOf(
        signed("Vertical", vertical) { copy(vertical = it) },
        signed("Horizontal", horizontal) { copy(horizontal = it) },
    )
    is Brush -> listOf(signed("Amount", amount) { copy(amount = it) })
    is Hdr -> listOf(
        amount("Strength", strength) { copy(strength = it) },
        signed("Brightness", brightness) { copy(brightness = it) },
        signed("Saturation", saturation) { copy(saturation = it) },
    )
    is Glow -> listOf(
        amount("Glow", amount) { copy(amount = it) },
        signed("Saturation", saturation) { copy(saturation = it) },
        signed("Warmth", warmth) { copy(warmth = it) },
    )
    is TonalContrast -> listOf(
        amount("High tones", high) { copy(high = it) },
        amount("Mid tones", mid) { copy(mid = it) },
        amount("Low tones", low) { copy(low = it) },
    )
    is Film -> listOf(
        amount("Strength", strength) { copy(strength = it) },
        amount("Grain", grain) { copy(grain = it) },
    )
    is Vintage -> listOf(
        amount("Strength", strength) { copy(strength = it) },
        amount("Vignette", vignette) { copy(vignette = it) },
    )
    is Retro -> listOf(
        amount("Strength", strength) { copy(strength = it) },
        amount("Light leak", lightLeak) { copy(lightLeak = it) },
        amount("Scratches", scratches) { copy(scratches = it) },
    )
    is Grunge -> listOf(
        amount("Strength", strength) { copy(strength = it) },
        amount("Texture", texture) { copy(texture = it) },
    )
    is BlackWhite -> listOf(
        signed("Brightness", brightness) { copy(brightness = it) },
        signed("Contrast", contrast) { copy(contrast = it) },
        amount("Grain", grain) { copy(grain = it) },
        amount("Vignette", vignette) { copy(vignette = it) },
    )
    is Vignette -> listOf(
        signed("Outer", outer) { copy(outer = it) },
        signed("Inner", inner) { copy(inner = it) },
        amount("Size", size) { copy(size = it) },
    )
    is LensBlur -> listOf(
        amount("Blur", blur) { copy(blur = it) },
        amount("Focus size", size) { copy(size = it) },
        amount("Transition", transition) { copy(transition = it) },
    ) + if (linear) listOf(Param("Angle", -90f, 90f, angle) { copy(angle = it) }) else emptyList()
    is Frame -> listOf(amount("Width", width) { copy(width = it) })
    is FitCanvas -> listOf(amount("Margin", margin) { copy(margin = it) })
    is Background -> if (mode == BackgroundMode.BLUR) listOf(amount("Blur", amount) { copy(amount = it) }) else emptyList()
    is ColorPop -> listOf(
        amount("Range", range) { copy(range = it) },
        amount("Softness", softness) { copy(softness = it) },
        amount("Fade others", fade) { copy(fade = it) },
        signed("Boost", boost) { copy(boost = it) },
        signed("Recolour", shift) { copy(shift = it) },
        signed("Lighten", light) { copy(light = it) },
        signed("Others' light", dim) { copy(dim = it) },
    )
    is ColorGrade -> listOf(
        amount("Shadows", shadowAmount) { copy(shadowAmount = it) },
        Param("Shadow hue", 0f, 360f, shadowHue) { copy(shadowHue = it) },
        amount("Midtones", midAmount) { copy(midAmount = it) },
        Param("Mid hue", 0f, 360f, midHue) { copy(midHue = it) },
        amount("Highlights", highAmount) { copy(highAmount = it) },
        Param("Light hue", 0f, 360f, highHue) { copy(highHue = it) },
        signed("Balance", balance) { copy(balance = it) },
    )
    is Dehaze -> listOf(signed("Dehaze", amount) { copy(amount = it) })
    is Portrait -> listOf(
        amount("Smooth skin", smooth) { copy(smooth = it) },
        amount("Glow", light) { copy(light = it) },
        signed("Skin warmth", warmth) { copy(warmth = it) },
    )
    is Digital -> listOf(
        amount("Strength", amount) { copy(amount = it) },
        amount("Size", size) { copy(size = it) },
    )
    is Pattern -> listOf(amount("Size", scale) { copy(scale = it) }) +
        if (behind) emptyList() else listOf(amount("Opacity", opacity) { copy(opacity = it) })
    is Lut -> listOf(amount("Strength", strength) { copy(strength = it) })
    is Bloom -> listOf(
        amount("Bloom", amount) { copy(amount = it) },
        amount("Size", size) { copy(size = it) },
        amount("Reach", reach) { copy(reach = it) },
        signed("Warmth", warmth) { copy(warmth = it) },
    )
    is Halation -> listOf(
        amount("Halation", amount) { copy(amount = it) },
        amount("Size", size) { copy(size = it) },
        amount("Reach", reach) { copy(reach = it) },
        amount("Amber", amber) { copy(amber = it) },
    )
    is Fringe -> listOf(signed("Amount", amount) { copy(amount = it) }) +
        if (shift) listOf(Param("Angle", -90f, 90f, angle) { copy(angle = it) }) else emptyList()
    is Denoise -> listOf(
        amount("Noise", smooth) { copy(smooth = it) },
        amount("Colour noise", color) { copy(color = it) },
        amount("Keep detail", detail) { copy(detail = it) },
    )
    is Flash -> listOf(
        amount("Flash", strength) { copy(strength = it) },
        amount("Falloff", falloff) { copy(falloff = it) },
        amount("Camera look", look) { copy(look = it) },
        amount("Crispness", crisp) { copy(crisp = it) },
    )
    is Expand -> listOf(
        amount("Left", left) { copy(left = it) },
        amount("Right", right) { copy(right = it) },
        amount("Top", top) { copy(top = it) },
        amount("Bottom", bottom) { copy(bottom = it) },
    )
    is HeadPose -> listOf(
        signed("Turn", turn) { copy(turn = it) },
        signed("Nod", nod) { copy(nod = it) },
        signed("Tilt", tilt) { copy(tilt = it) },
        amount("Head size", size) { copy(size = it) },
    )
    is ColorMix, is Curves, is Crop, is Selective, is Heal, is Erase, is Layers -> emptyList()
}
