package com.bismarkkoima.nubia

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bismarkkoima.nubia.core.hueColor
import kotlin.math.roundToInt

@Composable
fun ScrollRow(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically, content)

@Composable
fun <T> Chips(items: List<T>, selected: T?, label: (T) -> String, onSelect: (T) -> Unit) =
    ScrollRow { for (i in items) Choice95(label(i), i == selected) { onSelect(i) } }

private val hues = List(25) { Color(hueColor(it * 15f)) }

@Composable
fun LabelledSlider(label: String, value: Float, min: Float, max: Float, onDone: () -> Unit = {}, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(98.dp), style = MaterialTheme.typography.labelLarge)
        Slider95(
            value.coerceIn(min, max), { onChange(it.roundToInt().toFloat()) }, Modifier.weight(1f).semantics { contentDescription = label },
            min..max, onDone, hues.takeIf { label.endsWith("hue") },
        )
        Text(value.roundToInt().toString(), Modifier.width(44.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelLarge)
    }
}

private val swatches = listOf(
    "White" to 0xFFFFFFFF, "Black" to 0xFF111111, "Grey" to 0xFF8C8C8C, "Cream" to 0xFFF3E6CF, "Gold" to 0xFFE8B04A, "Orange" to 0xFFE8742C,
    "Red" to 0xFFD63A2F, "Pink" to 0xFFF08BB4, "Purple" to 0xFF7B4FC9, "Blue" to 0xFF2F6FDB, "Sky" to 0xFF7CC4F0, "Teal" to 0xFF1E9E8F,
    "Green" to 0xFF3F9E4D, "Brown" to 0xFF6B4226,
)

@Composable
fun Swatches(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
        for ((name, c) in swatches) {
            val on = c.toInt() == selected
            Box(
                Modifier.size(48.dp).selectable(on) { onSelect(c.toInt()) }.semantics { contentDescription = name }.padding(6.dp)
                    .then(if (on) Modifier.border(3.dp, Nile) else Modifier).padding(4.dp).bevel(false, Color(c)),
            )
        }
    }
}
