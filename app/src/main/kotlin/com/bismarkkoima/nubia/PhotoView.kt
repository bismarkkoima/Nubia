package com.bismarkkoima.nubia

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.min
import kotlin.math.roundToInt

/** What a tool does with touches on the photo. Positions are fractions of the photo, and [rect] is it on screen. */
open class PhotoTouch {
    open fun down(p: Offset, rect: Rect) {}
    /** [total] is the movement since the finger went down, as fractions of the photo. */
    open fun drag(p: Offset, total: Offset) {}
    open fun up() {}
    open fun cancel() {}
    open fun tap(p: Offset) {}
    /** Two fingers. Return true to use the gesture; otherwise the photo zooms. */
    open fun pinch(center: Offset, pan: Offset, zoom: Float, rotation: Float): Boolean = false
}

@Composable
fun PhotoView(
    bitmap: ImageBitmap?, description: String, modifier: Modifier = Modifier, touch: PhotoTouch? = null,
    overlay: DrawScope.(Rect) -> Unit = {},
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val handler by rememberUpdatedState(touch)
    val picture by rememberUpdatedState(bitmap)

    fun rectFor(size: Size): Rect {
        val b = picture ?: return Rect(Offset.Zero, size)
        val k = min(size.width / b.width, size.height / b.height) * zoom
        val s = Size(b.width * k, b.height * k)
        return Rect(Offset((size.width - s.width) / 2 + pan.x, (size.height - s.height) / 2 + pan.y), s)
    }

    Canvas(
        modifier.clipToBounds().semantics { contentDescription = description }.pointerInput(Unit) {
            awaitEachGesture {
                val first = awaitFirstDown()
                val box = Size(size.width.toFloat(), size.height.toFloat())
                val rect = rectFor(box)
                fun part(o: Offset) = Offset((o.x - rect.left) / rect.width, (o.y - rect.top) / rect.height)
                val start = part(first.position)
                var moved = false
                var pinching = false
                handler?.down(start, rect)
                while (true) {
                    val e = awaitPointerEvent()
                    val fingers = e.changes.count { it.pressed }
                    if (fingers >= 2) {
                        if (!pinching) { pinching = true; handler?.cancel() }
                        val z = e.calculateZoom()
                        val d = e.calculatePan()
                        val used = handler?.pinch(
                            part(e.calculateCentroid()), Offset(d.x / rect.width, d.y / rect.height), z, e.calculateRotation(),
                        ) ?: false
                        if (!used) {
                            val old = zoom
                            zoom = (zoom * z).coerceIn(1f, 8f)
                            val c = e.calculateCentroid() - Offset(box.width / 2, box.height / 2)
                            pan = if (zoom == 1f) Offset.Zero else {
                                val p = (pan - c) * (zoom / old) + c + d
                                val mx = box.width * (zoom - 1) / 2
                                val my = box.height * (zoom - 1) / 2
                                Offset(p.x.coerceIn(-mx, mx), p.y.coerceIn(-my, my))
                            }
                        }
                        e.changes.forEach { it.consume() }
                    } else if (fingers == 1 && !pinching) {
                        val c = e.changes.first { it.pressed }
                        if (!moved && (c.position - first.position).getDistance() > viewConfiguration.touchSlop) moved = true
                        if (moved) handler?.drag(part(c.position), part(c.position) - start)
                        c.consume()
                    }
                    if (fingers == 0) break
                }
                if (!pinching) { if (moved) handler?.up() else { handler?.cancel(); handler?.tap(start) } }
            }
        },
    ) {
        val b = bitmap ?: return@Canvas
        val r = rectFor(size)
        if (b.hasAlpha) clipRect(r.left, r.top, r.right, r.bottom) {
            // Checkerboard behind clear areas.
            val cell = 24f
            drawRect(Color(0xFF6B6660), r.topLeft, r.size)
            var y = 0
            while (y * cell < r.height) {
                var x = y % 2
                while (x * cell < r.width) { drawRect(Color(0xFF8A847C), r.topLeft + Offset(x * cell, y * cell), Size(cell, cell)); x += 2 }
                y++
            }
        }
        drawImage(
            b, dstOffset = IntOffset(r.left.roundToInt(), r.top.roundToInt()),
            dstSize = IntSize(r.width.roundToInt(), r.height.roundToInt()), filterQuality = FilterQuality.Medium,
        )
        overlay(r)
    }
}
