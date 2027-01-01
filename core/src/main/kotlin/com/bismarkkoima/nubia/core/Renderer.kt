package com.bismarkkoima.nubia.core

/** Supplies pictures the engine cannot make itself: layer photos and drawn text. */
interface Assets {
    /** The stored photo, at least about [side] pixels on its long side where it has them. */
    fun photo(id: String, side: Int): Image?

    /** The text drawn on a transparent background, about [width] pixels wide. */
    fun text(content: TextContent, width: Int): Image?

    /** One of the app's stickers, or null when there is none by that name. */
    fun sticker(id: String): Image? = null

    fun lut(id: String): Lut3D? = null

    object None : Assets {
        override fun photo(id: String, side: Int): Image? = null
        override fun text(content: TextContent, width: Int): Image? = null
    }
}

/** Never changes the image it is given. */
class Renderer(private val assets: Assets = Assets.None) {
    fun render(source: Image, ops: List<EditOp>): Image = ops.fold(source) { img, op -> apply(img, op) }

    fun apply(img: Image, op: EditOp): Image = when (op) {
        is Tune -> tune(img, op)
        is Details -> details(img, op)
        is Curves -> curves(img, op)
        is WhiteBalance -> whiteBalance(img, op)
        is Crop -> crop(img, op)
        is Rotate -> rotate(img, op)
        is Perspective -> perspective(img, op)
        is Selective -> selective(img, op)
        is Brush -> brush(img, op)
        is Heal -> heal(img, op)
        is Hdr -> hdr(img, op)
        is Glow -> glow(img, op)
        is TonalContrast -> tonalContrast(img, op)
        is Film -> film(img, op)
        is Vintage -> vintage(img, op)
        is Retro -> retro(img, op)
        is Grunge -> grunge(img, op)
        is BlackWhite -> blackWhite(img, op)
        is Vignette -> vignette(img, op)
        is LensBlur -> lensBlur(img, op)
        is Frame -> frame(img, op)
        is FitCanvas -> fitCanvas(img, op)
        is Layers -> op.layers.fold(img) { acc, layer -> drawLayer(acc, layer, assets) }
        is Background -> background(img, op, assets)
        is ColorPop -> colorPop(img, op)
        is ColorMix -> colorMix(img, op)
        is ColorGrade -> colorGrade(img, op)
        is Dehaze -> dehaze(img, op)
        is Portrait -> portrait(img, op)
        is Digital -> digital(img, op)
        is Pattern -> pattern(img, op)
        is Lut -> lut(img, op, assets)
        is Bloom -> bloom(img, op)
        is Halation -> halation(img, op)
        is Fringe -> fringe(img, op)
        is Denoise -> denoise(img, op)
        is Flash -> flash(img, op)
        is Erase -> erase(img, op)
        is Expand -> expand(img, op)
        is HeadPose -> headPose(img, op)
    }
}

/** Turns a -100..100 amount into -1..1, whatever a preset file holds. */
internal fun Float.unit(): Float = if (isNaN()) 0f else coerceIn(-100f, 100f) / 100f
internal fun Float.unit0(): Float = unit().coerceAtLeast(0f)
