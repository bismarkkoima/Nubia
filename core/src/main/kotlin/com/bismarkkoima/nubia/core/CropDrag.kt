package com.bismarkkoima.nubia.core

import kotlin.math.abs
import kotlin.math.min

private const val MIN_CROP = .05f

/**
 * Moves the crop box from where the drag began. [hx] and [hy] say which side is held: -1 left/top, 1 right/bottom,
 * 0 neither. With both 0 the whole box moves. [ratio] is width/height in fractions of the photo, or null for any shape.
 */
fun Crop.dragged(hx: Int, hy: Int, dx: Float, dy: Float, ratio: Float? = null): Crop {
    val w0 = right - left
    val h0 = bottom - top
    if (hx == 0 && hy == 0) {
        val l = (left + dx).coerceIn(0f, (1 - w0).coerceAtLeast(0f))
        val t = (top + dy).coerceIn(0f, (1 - h0).coerceAtLeast(0f))
        return Crop(l, t, l + w0, t + h0)
    }
    val cx = (left + right) / 2
    val cy = (top + bottom) / 2
    val maxW = when { hx > 0 -> 1 - left; hx < 0 -> right; else -> 2 * min(cx, 1 - cx) }
    val maxH = when { hy > 0 -> 1 - top; hy < 0 -> bottom; else -> 2 * min(cy, 1 - cy) }
    var w = (w0 + hx * dx).coerceAtLeast(MIN_CROP)
    var h = (h0 + hy * dy).coerceAtLeast(MIN_CROP)
    if (ratio == null) {
        w = min(w, maxW)
        h = min(h, maxH)
    } else {
        if (hx != 0 && (hy == 0 || abs(dx) >= abs(dy))) h = w / ratio else w = h * ratio
        val k = minOf(1f, maxW / w, maxH / h)
        w *= k
        h *= k
    }
    val l = when { hx > 0 -> left; hx < 0 -> right - w; else -> cx - w / 2 }
    val t = when { hy > 0 -> top; hy < 0 -> bottom - h; else -> cy - h / 2 }
    return Crop(l.coerceAtLeast(0f), t.coerceAtLeast(0f), (l + w).coerceAtMost(1f), (t + h).coerceAtMost(1f))
}

/** The largest centred box of the given shape. */
fun centredCrop(ratio: Float): Crop {
    val w = min(1f, ratio)
    val h = min(1f, 1 / ratio)
    return Crop((1 - w) / 2, (1 - h) / 2, (1 + w) / 2, (1 + h) / 2)
}
