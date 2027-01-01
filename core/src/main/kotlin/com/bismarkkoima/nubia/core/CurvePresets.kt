package com.bismarkkoima.nubia.core

import kotlin.math.max
import kotlin.math.pow

class CurvePreset(val name: String, val curves: Curves)

private fun line(vararg p: Pair<Double, Double>) = p.map { CurvePoint(it.first.toFloat(), it.second.toFloat()) }

/** A channel bent at its ends and at a quarter, half and three quarters of the way. */
private fun bend(black: Double, low: Double, mid: Double, high: Double, white: Double) =
    line(0.0 to black, .25 to low, .5 to mid, .75 to high, 1.0 to white)

private val deep = line(0.0 to 0.0, .22 to .15, .5 to .5, .78 to .86, 1.0 to 1.0)
private val matte = line(0.0 to .08, .2 to .2, .5 to .52, .8 to .84, 1.0 to .95)

/** Plain tone curves first, then colour moods. Each mood comes in two strengths: 1 is mild and 2 is strong. */
val curvePresets = listOf(
    CurvePreset("Neutral", Curves()),
    CurvePreset("Soft contrast", Curves(line(0.0 to 0.0, .25 to .21, .75 to .8, 1.0 to 1.0))),
    CurvePreset("Hard contrast", Curves(line(0.0 to 0.0, .25 to .13, .5 to .5, .75 to .88, 1.0 to 1.0))),
    CurvePreset("Brighten", Curves(line(0.0 to 0.0, .4 to .53, 1.0 to 1.0))),
    CurvePreset("Darken", Curves(line(0.0 to 0.0, .55 to .42, 1.0 to 1.0))),
    CurvePreset("Faded", Curves(line(0.0 to .15, .3 to .34, .7 to .74, 1.0 to .92))),
    CurvePreset("Savanna 1", Curves(red = bend(.02, .28, .54, .79, 1.0), blue = bend(.0, .21, .44, .69, .93))),
    CurvePreset("Savanna 2", Curves(matte, bend(.04, .31, .58, .83, 1.0), bend(.01, .26, .51, .76, .98), bend(.0, .17, .39, .63, .86))),
    CurvePreset("Lagoon 1", Curves(red = bend(.0, .2, .47, .76, 1.0), blue = bend(.05, .3, .53, .75, .97))),
    CurvePreset("Lagoon 2", Curves(deep, bend(.0, .15, .43, .76, 1.0), bend(.03, .28, .52, .76, .98), bend(.1, .35, .55, .73, .92))),
    CurvePreset("Acacia 1", Curves(red = bend(.0, .23, .48, .74, .98), green = bend(.02, .28, .53, .77, 1.0), blue = bend(.02, .23, .46, .71, .95))),
    CurvePreset("Acacia 2", Curves(matte, bend(.0, .2, .46, .74, .97), bend(.05, .3, .55, .78, .98), bend(.03, .21, .42, .66, .88))),
    CurvePreset("Ember 1", Curves(deep, red = bend(.02, .29, .55, .79, 1.0), blue = bend(.03, .23, .45, .7, .95))),
    CurvePreset("Ember 2", Curves(deep, bend(.06, .34, .6, .84, 1.0), bend(.0, .22, .48, .75, .98), bend(.06, .22, .4, .63, .86))),
    CurvePreset("Frost 1", Curves(red = bend(.0, .22, .47, .73, .97), blue = bend(.03, .29, .55, .8, 1.0))),
    CurvePreset("Frost 2", Curves(line(0.0 to .04, .5 to .55, 1.0 to 1.0), bend(.0, .18, .43, .7, .94), bend(.01, .25, .5, .76, .99), bend(.09, .35, .6, .83, 1.0))),
    CurvePreset("Petal 1", Curves(line(0.0 to .05, .5 to .54, 1.0 to .98), red = bend(.03, .29, .54, .79, 1.0), green = bend(.0, .23, .47, .73, .97))),
    CurvePreset("Petal 2", Curves(line(0.0 to .09, .5 to .56, 1.0 to .97), bend(.05, .33, .59, .82, 1.0), bend(.0, .21, .44, .7, .95), bend(.05, .29, .53, .76, .97))),
    CurvePreset("Dusk 1", Curves(red = bend(.03, .26, .5, .77, 1.0), green = bend(.0, .22, .47, .74, .98), blue = bend(.08, .31, .53, .74, .95))),
    CurvePreset("Dusk 2", Curves(deep, bend(.07, .29, .53, .8, 1.0), bend(.0, .19, .44, .73, .96), bend(.17, .38, .55, .72, .88))),
    CurvePreset("Slide 1", Curves(red = bend(.0, .2, .5, .8, 1.0), green = bend(.0, .23, .51, .79, 1.0), blue = bend(.06, .28, .5, .72, .94))),
    CurvePreset("Slide 2", Curves(red = bend(.0, .13, .5, .87, 1.0), green = bend(.0, .19, .53, .84, 1.0), blue = bend(.14, .32, .5, .68, .86))),
    CurvePreset("Kiosk 1", Curves(matte, red = bend(.02, .27, .52, .76, .98), green = bend(.03, .28, .52, .76, .98), blue = bend(.0, .22, .46, .72, .95))),
    CurvePreset("Kiosk 2", Curves(line(0.0 to .14, .25 to .29, .6 to .62, 1.0 to .9), bend(.04, .3, .55, .77, .97), bend(.05, .29, .53, .76, .97), bend(.03, .22, .43, .66, .88))),
)

/** How much of the photo lies at each of 256 levels, for brightness, red, green and blue. The tallest is about 1. */
fun histogram(img: Image): List<FloatArray> {
    val s = img.fittedTo(512)
    val n = List(4) { FloatArray(256) }
    for (p in s.px) if (p ushr 24 > 127) {
        val r = (p shr 16) and 255; val g = (p shr 8) and 255; val b = p and 255
        n[0][to8(luma(r / 255f, g / 255f, b / 255f))]++
        n[1][r]++; n[2][g]++; n[3][b]++
    }
    // One clipped or flat area should not squash the rest, so the scale ignores the few tallest levels.
    val top = max(1f, n.flatMap { it.asList() }.sortedDescending()[24])
    return n.map { a -> FloatArray(256) { i -> ((a[max(0, i - 1)] + 2 * a[i] + a[minOf(255, i + 1)]) / 4 / top).coerceAtMost(1f).pow(.7f) } }
}
