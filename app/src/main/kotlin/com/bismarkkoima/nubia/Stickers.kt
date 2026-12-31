package com.bismarkkoima.nubia

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class Sticker(val id: String, val label: String)
class StickerPack(val name: String, val years: String, val stickers: List<Sticker>)

/** The stickers inside the app. tools/stickers draws them and writes the index read here. */
class StickerBook(private val context: Context) {
    val packs: List<StickerPack>
    private val byId: Map<String, Sticker>
    private val thumbs = object : LruCache<String, ImageBitmap>(12 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height / 256
    }

    init {
        val found = mutableListOf<Triple<String, String, MutableList<Sticker>>>()
        context.assets.open("stickers/index.txt").bufferedReader().forEachLine { l ->
            val (a, b) = l.split('\t').takeIf { it.size == 2 } ?: return@forEachLine
            if (a.startsWith("# ")) found += Triple(a.drop(2), b, mutableListOf()) else found.last().third += Sticker(a, b)
        }
        packs = found.map { StickerPack(it.first, it.second, it.third) }
        byId = packs.flatMap { it.stickers }.associateBy { it.id }
    }

    operator fun get(id: String): Sticker? = byId[id]
    fun label(id: String): String = byId[id]?.label ?: "Sticker"

    /** Null for a name that is not in the index, so a saved edit can never reach another file. */
    fun picture(id: String, shrink: Int = 1): Bitmap? {
        if (id !in byId) return null
        val o = BitmapFactory.Options().apply { inSampleSize = shrink }
        return runCatching { context.assets.open("stickers/$id.webp").use { BitmapFactory.decodeStream(it, null, o) } }.getOrNull()
    }

    /** Makes tall and wide stickers cover about the same area: under 1 for tall ones, over 1 for wide ones. */
    fun shape(id: String): Float = thumb(id)?.let { sqrt(it.width / it.height.toFloat()).coerceIn(.5f, 1.6f) } ?: 1f

    fun cachedThumb(id: String): ImageBitmap? = thumbs.get(id)
    fun thumb(id: String): ImageBitmap? = thumbs.get(id) ?: picture(id, 2)?.asImageBitmap()?.also { thumbs.put(id, it) }
}

private val emoji = listOf("❤️", "🔥", "✨", "😂", "😍", "😎", "🥳", "🙏", "👑", "🌍", "🌞", "🌙", "⭐", "🌈", "🌸", "🌴", "🦁", "🦒", "🐘", "🦋", "⚽", "🎵", "🎉", "📍", "💯", "✅", "➡️", "💬")

private const val STARRED = -1

@Composable
fun StickerTray(model: EditorModel, onSticker: (String) -> Unit, onEmoji: (String) -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val book = model.stickers
    var tab by rememberSaveableInt(0)
    val tabs = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val names = remember(book) { book.packs.map { it.name } + "Emoji" }
    val pack = book.packs.getOrNull(tab)
    fun go(to: Int) { tab = to.coerceIn(names.indices); scope.launch { tabs.animateScrollToItem(tab) } }

    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        IconBtn95(Icons.Filled.Star, "Starred stickers", { tab = STARRED }, primary = tab == STARRED)
        IconBtn95(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous pack", { go(tab - 1) }, enabled = tab > 0)
        LazyRow(Modifier.weight(1f).testTag("packs"), tabs, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            itemsIndexed(names) { i, n -> Choice95(n, i == tab) { go(i) } }
        }
        IconBtn95(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next pack", { go(tab + 1) }, enabled = tab < names.lastIndex)
    }
    val shown = if (tab == STARRED) model.starred.mapNotNull { book[it] } else pack?.stickers.orEmpty()
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            when { tab == STARRED -> "Your starred stickers"; pack != null -> "In the style of ${pack.years}"; else -> "Drawn by your phone" },
            Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
        )
        Btn95(onClose, primary = true) { Text("Done") }
    }
    if (tab == STARRED && shown.isEmpty()) {
        Text("Tap the star on a sticker to keep it here.", Modifier.fillMaxWidth().height(GRID).padding(20.dp), style = MaterialTheme.typography.bodyMedium)
        return
    }
    // A new grid for each pack, so that every pack opens at its start.
    key(tab) {
        LazyHorizontalGrid(
            GridCells.Fixed(2), Modifier.fillMaxWidth().height(GRID).testTag("stickers"), rememberLazyGridState(),
            PaddingValues(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (tab == names.lastIndex) items(emoji) { e ->
                Box(Modifier.width(TILE).bevel().clickable(role = Role.Button) { onEmoji(e) }, Alignment.Center) { Text(e, style = MaterialTheme.typography.headlineLarge) }
            } else items(shown, { it.id }) { s -> Tile(book, s, s.id in model.starred, { onSticker(s.id) }) { model.star(s.id) } }
        }
    }
}

private val TILE = 92.dp
private val GRID = 188.dp

@Composable
private fun rememberSaveableInt(v: Int) = androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(v) }

@Composable
private fun Tile(book: StickerBook, s: Sticker, starred: Boolean, onClick: () -> Unit, onStar: () -> Unit) {
    val pic by produceState(book.cachedThumb(s.id), s.id) { if (value == null) value = withContext(Dispatchers.IO) { book.thumb(s.id) } }
    Box(Modifier.width(TILE).bevel()) {
        Box(Modifier.fillMaxSize().clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = s.label }.padding(9.dp), Alignment.Center) {
            pic?.let { Image(it, null, Modifier.fillMaxSize()) }
        }
        Box(
            Modifier.align(Alignment.BottomStart).size(36.dp).clickable(role = Role.Checkbox, onClick = onStar)
                .semantics { contentDescription = if (starred) "Remove star from ${s.label}" else "Star ${s.label}" },
            Alignment.Center,
        ) {
            Icon(Icons.Filled.Star, null, Modifier.size(22.dp), if (starred) Ink else Color.White.copy(alpha = .85f))
            Icon(if (starred) Icons.Filled.Star else Icons.Outlined.StarOutline, null, Modifier.size(if (starred) 17.dp else 22.dp), if (starred) Gold else Ink.copy(alpha = .55f))
        }
    }
}
