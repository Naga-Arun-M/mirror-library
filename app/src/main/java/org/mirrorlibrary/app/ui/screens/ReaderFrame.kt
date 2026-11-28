package org.mirrorlibrary.app.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.AppSettings
import org.mirrorlibrary.app.data.BookEntity
import org.mirrorlibrary.app.data.Bookmark
import org.mirrorlibrary.app.data.ReadingStore
import org.mirrorlibrary.app.data.TocItem
import org.mirrorlibrary.app.data.sameSpot
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.MirrorTheme

class ReaderPalette(val bg: Color, val fg: Color, val accent: Color, val dim: Color, val light: Boolean)

fun readerPalette(setting: String, t: MirrorTheme): ReaderPalette = when (setting) {
    "paper" -> ReaderPalette(Color(0xFFF7F3E8), Color(0xFF222222), Color(0xFF8A5A1E), Color(0xFF6E6552), true)
    "sepia" -> ReaderPalette(Color(0xFFF1E4C8), Color(0xFF3B2F1E), Color(0xFF8A4B1E), Color(0xFF7A6A52), true)
    "black" -> ReaderPalette(Color(0xFF000000), Color(0xFFCFCFCF), t.gold, Color(0xFF8A8A8A), false)
    else -> ReaderPalette(t.skyTop, t.onSurface, t.gold, t.onSurfaceDim, t.light)
}

fun Color.css(): String = "#%06X".format(toArgb() and 0xFFFFFF)

/** Saves position and progress shortly after they change, and once more when the reader closes. */
@Composable
fun SaveProgress(vm: LibraryViewModel, book: BookEntity, store: ReadingStore, snapshot: () -> Pair<Float, String>) {
    val current by rememberUpdatedState(snapshot)
    LaunchedEffect(book.id) {
        snapshotFlow { current() }.collectLatest { (p, loc) ->
            delay(600)
            store.savePosition(book.id, loc)
            vm.saveProgress(book.id, p)
        }
    }
    DisposableEffect(book.id) {
        onDispose {
            val (p, loc) = current()
            store.savePosition(book.id, loc)
            vm.saveProgress(book.id, p)
        }
    }
}

@Composable
fun ReaderMessage(text: String, palette: ReaderPalette, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().background(palette.bg), contentAlignment = Alignment.Center) {
        Text(text, color = palette.dim, style = MaterialTheme.typography.bodyLarge)
        BackButton(onBack, Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = insetTop(12)))
    }
}

@Composable
private fun BarButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(RoundedCornerShape(21.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun BookmarkButton(palette: ReaderPalette, bookmarks: List<Bookmark>, loc: () -> String, onClick: () -> Unit) {
    val here = loc()
    val on = bookmarks.any { sameSpot(it.location, here) }
    BarButton(onClick) {
        Icon(Icons.Filled.Star, contentDescription = "Bookmark", tint = if (on) palette.accent else palette.dim)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderFrame(
    book: BookEntity,
    palette: ReaderPalette,
    settings: AppSettings,
    store: ReadingStore,
    loc: () -> String,
    label: () -> String,
    contents: List<TocItem>,
    onGoto: (String) -> Unit,
    onBack: () -> Unit,
    bottom: @Composable () -> Unit,
    content: @Composable (onTap: () -> Unit) -> Unit,
) {
    val t = LocalMirrorTheme.current
    val view = LocalView.current
    val bookmarks = remember(book.id) { mutableStateListOf<Bookmark>().apply { addAll(store.bookmarks(book.id)) } }
    var chrome by remember { mutableStateOf(true) }
    var sheet by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        delay(1800)
        chrome = false
    }
    DisposableEffect(palette.light) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = palette.light
            c.isAppearanceLightNavigationBars = palette.light
        }
        onDispose {
            if (window != null) {
                val c = WindowCompat.getInsetsController(window, view)
                c.isAppearanceLightStatusBars = t.light
                c.isAppearanceLightNavigationBars = t.light
            }
        }
    }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        Box(Modifier.fillMaxSize().padding(top = insetTop(), bottom = insetBottom())) {
            content { chrome = !chrome }
        }

        AnimatedVisibility(
            visible = chrome,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(), exit = fadeOut(),
        ) {
            Row(
                Modifier.fillMaxWidth().background(palette.bg.copy(alpha = 0.96f))
                    .padding(start = 12.dp, end = 8.dp, bottom = 8.dp).padding(top = insetTop(8)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackButton(onBack)
                Text(
                    book.title, Modifier.weight(1f).padding(horizontal = 12.dp),
                    color = palette.fg, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                )
                BookmarkButton(palette, bookmarks, loc) {
                    val here = loc()
                    val existing = bookmarks.firstOrNull { sameSpot(it.location, here) }
                    if (existing != null) bookmarks.remove(existing)
                    else bookmarks.add(0, Bookmark(here, label(), System.currentTimeMillis()))
                    store.saveBookmarks(book.id, bookmarks.toList())
                }
                BarButton({ sheet = 2 }) { Text("Aa", color = palette.fg, style = MaterialTheme.typography.titleSmall) }
                BarButton({ sheet = 1 }) { Icon(Icons.Filled.Menu, contentDescription = "Contents", tint = palette.fg) }
            }
        }

        AnimatedVisibility(
            visible = chrome,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(), exit = fadeOut(),
        ) {
            Column(
                Modifier.fillMaxWidth().background(palette.bg.copy(alpha = 0.96f))
                    .padding(horizontal = 20.dp).padding(top = 8.dp, bottom = insetBottom(12)),
            ) { bottom() }
        }
    }

    if (sheet == 1) {
        ModalBottomSheet(onDismissRequest = { sheet = 0 }) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(horizontal = 24.dp)) {
                if (contents.isNotEmpty()) {
                    item { Text("Contents", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp)) }
                    items(contents) { c ->
                        Text(
                            c.title, style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth().clickable { sheet = 0; onGoto(c.loc) }.padding(vertical = 10.dp),
                        )
                    }
                    item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
                }
                item { Text("Bookmarks", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp)) }
                if (bookmarks.isEmpty()) {
                    item { Text("None yet. Tap the star at the top to save your place.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 24.dp)) }
                } else {
                    items(bookmarks.toList()) { b ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                b.label.ifBlank { "Bookmark" }, style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).clickable { sheet = 0; onGoto(b.location) }.padding(vertical = 8.dp),
                            )
                            Text(
                                "Remove", style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.clickable {
                                    bookmarks.remove(b)
                                    store.saveBookmarks(book.id, bookmarks.toList())
                                }.padding(8.dp),
                            )
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
    if (sheet == 2) {
        ModalBottomSheet(onDismissRequest = { sheet = 0 }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Reading", style = MaterialTheme.typography.titleMedium)
                OptionRow(
                    "Text size",
                    listOf("A−" to -1, "${settings.readerSize}" to 0, "A+" to 1),
                    selected = 0,
                ) { d -> if (d != 0) settings.updateReader(size = (settings.readerSize + d).coerceIn(12, 36)) }
                OptionRow("Line spacing", listOf("Tight" to 1.35f, "Normal" to 1.55f, "Loose" to 1.85f), settings.readerLine) {
                    settings.updateReader(line = it)
                }
                OptionRow("Margins", listOf("Narrow" to 10, "Normal" to 20, "Wide" to 34), settings.readerMargin) {
                    settings.updateReader(margin = it)
                }
                OptionRow("Font", listOf("Serif" to "serif", "Sans" to "sans", "Mono" to "mono"), settings.readerFont) {
                    settings.updateReader(font = it)
                }
                OptionRow(
                    "Background",
                    listOf("Theme" to "theme", "Paper" to "paper", "Sepia" to "sepia", "Black" to "black"),
                    settings.readerBg,
                ) { settings.updateReader(bg = it) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> OptionRow(label: String, options: List<Pair<String, T>>, selected: T, onPick: (T) -> Unit) {
    val t = LocalMirrorTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((text, value) in options) {
                val on = value == selected
                val shape = RoundedCornerShape(50)
                Box(
                    Modifier.clip(shape)
                        .background(if (on) t.gold else Color.Transparent)
                        .border(1.dp, if (on) t.gold else t.onSurface.copy(alpha = 0.35f), shape)
                        .clickable { onPick(value) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = if (on) t.skyTop else t.onSurface)
                }
            }
        }
    }
}
