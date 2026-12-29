package com.bismarkkoima.nubia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

// The look: raised sandstone panels with hard edges, and Nile-blue title bars.
val Gold = Color(0xFFF0B63F)
val Sand = Color(0xFFCFC8BA)
val Ink = Color(0xFF1B1815)
val Nile = Color(0xFF22307E)
val Desk = Color(0xFF1C1C1C) // Neutral, so it does not colour how a photo looks.
private val Lit = Color(0xFFF9F6EF)
private val Shade = Color(0xFF8C8577)
private val Deep = Color(0xFF3A352E)

val Serif = FontFamily(Font(R.font.source_serif_regular), Font(R.font.source_serif_semibold, FontWeight.SemiBold))

/** Two-step edges that make a panel stand out, or look pressed in. */
fun Modifier.bevel(raised: Boolean = true, face: Color = Sand) = drawBehind {
    val e = 1.5.dp.toPx()
    drawRect(face)
    fun edge(i: Int, top: Color, bottom: Color) {
        val o = e * i
        val w = size.width - 2 * o
        val h = size.height - 2 * o
        drawRect(bottom, Offset(o, size.height - o - e), Size(w, e))
        drawRect(bottom, Offset(size.width - o - e, o), Size(e, h))
        drawRect(top, Offset(o, o), Size(w, e))
        drawRect(top, Offset(o, o), Size(e, h))
    }
    if (raised) { edge(0, Lit, Deep); edge(1, Lit.copy(alpha = .5f), Shade) } else { edge(0, Shade, Lit); edge(1, Deep, Color.Transparent) }
}

@Composable
fun Btn95(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, on: Boolean = false, primary: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val face = when { on -> Nile; primary -> Gold; else -> Sand }
    val ink = when { !enabled -> Shade; on -> Color.White; else -> Ink }
    Row(
        modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).padding(vertical = 3.dp)
            .bevel(!(on || pressed), face)
            .clickable(source, null, enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) { ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() } }
    }
}

@Composable
fun IconBtn95(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true, primary: Boolean = false) =
    Btn95(onClick, Modifier.size(48.dp).semantics { contentDescription = label }, enabled, primary = primary) { Icon(icon, null, Modifier.requiredSize(22.dp)) }

@Composable
fun TitleBar95(title: String, onClose: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Nile, Color(0xFF4A6BC4)))).heightIn(min = 40.dp).padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f).padding(vertical = 6.dp), Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onClose != null) IconBtn95(Icons.Filled.Close, "Close", onClose)
    }
}

@Composable
fun Window95(title: String, modifier: Modifier = Modifier, onClose: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.bevel().padding(6.dp)) {
        TitleBar95(title, onClose)
        content()
    }
}

@Composable
fun Dialog95(title: String, onClose: () -> Unit, buttons: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onClose) {
        Window95(title, Modifier.fillMaxWidth(), onClose) {
            Column(Modifier.weight(1f, fill = false).padding(14.dp), content = content)
            Row(Modifier.fillMaxWidth().padding(8.dp), Arrangement.spacedBy(8.dp, Alignment.End), content = buttons)
        }
    }
}

@Composable
fun Choice95(label: String, on: Boolean, swatch: Color? = null, onClick: () -> Unit) {
    Btn95(onClick, Modifier.semantics { selected = on }, on = on) {
        if (swatch != null) {
            Box(Modifier.size(18.dp).background(Color.White).padding(1.5.dp).background(swatch))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Slider95(value: Float, onChange: (Float) -> Unit, modifier: Modifier, range: ClosedFloatingPointRange<Float>, onDone: () -> Unit, rainbow: List<Color>? = null) {
    Slider(
        value, onChange, modifier, valueRange = range, onValueChangeFinished = onDone,
        thumb = { Box(Modifier.size(18.dp, 32.dp).bevel(face = Gold)) },
        track = {
            Box(Modifier.fillMaxWidth().height(if (rainbow != null) 16.dp else 10.dp).bevel(false, Color(0xFFB1A998))) {
                if (rainbow != null) Box(Modifier.fillMaxSize().padding(3.dp).background(Brush.horizontalGradient(rainbow)))
            }
        },
    )
}
