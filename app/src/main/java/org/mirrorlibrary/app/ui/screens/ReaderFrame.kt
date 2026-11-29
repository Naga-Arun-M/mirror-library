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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import android.content.pm.ActivityInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.AppSettings
import org.mirrorlibrary.app.data.BookEntity
import org.mirrorlibrary.app.data.Bookmark
import org.mirrorlibrary.app.data.Highlight
import org.mirrorlibrary.app.data.ReadingStore
import org.mirrorlibrary.app.data.TocItem
import org.mirrorlibrary.app.data.sameSpot
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.MirrorTheme

class ReaderPalette(val bg: Color, val fg: Color, val accent: Color, val dim: Color, val light: Boolean)

fun readerPalette(setting: String, t: MirrorTheme): ReaderPalette = when (setting) {
    "paper" -> ReaderPalette(Color(0xFFF7F3E8), Color(0xFF222222), Color(0xFF8A5A1E), Color(0xFF6E6552), true)
    "sepia" -> ReaderPalette(Color(0xFFF1E4C8), Color(0xFF3B2F1E), Color(0xFF8A4B1E), Color(0xFF7A6A52), true)
    "white" -> ReaderPalette(Color(0xFFFFFFFF), Color(0xFF111111), Color(0xFF444444), Color(0xFF777777), true)
    "grey" -> ReaderPalette(Color(0xFF2B2D33), Color(0xFFD0D0D0), t.gold, Color(0xFF9A9A9A), false)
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
    onSearch: ((String) -> List<TocItem>)? = null,
    highlights: List<Highlight> = emptyList(),
    onHighlightEdit: (Highlight, String?) -> Unit = { _, _ -> },
    progress: () -> Float = { 0f },
    onSeek: ((Float) -> Unit)? = null,
    onTurn: ((Int) -> Unit)? = null,
    content: @Composable (onTap: () -> Unit) -> Unit,
) {
    val t = LocalMirrorTheme.current
    val view = LocalView.current
    val bookmarks = remember(book.id) { mutableStateListOf<Bookmark>().apply { addAll(store.bookmarks(book.id)) } }
    var chrome by remember { mutableStateOf(true) }
    var sheet by remember { mutableIntStateOf(0) }
    var panelOpen by remember { mutableStateOf(false) }
    var noteFor by remember { mutableStateOf<Highlight?>(null) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<TocItem>?>(null) }
    var searching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val history = remember { mutableStateListOf<String>() }
    val goto: (String) -> Unit = { l ->
        history.add(loc())
        onGoto(l)
    }
    var autoSecs by remember { mutableIntStateOf(0) }
    LaunchedEffect(autoSecs, onTurn) {
        val turn = onTurn
        if (autoSecs > 0 && turn != null) {
            while (true) {
                delay(autoSecs * 1000L)
                turn(1)
            }
        }
    }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val orient = settings.opt("orient", "auto")
    DisposableEffect(orient) {
        val a = view.context as? Activity
        a?.requestedOrientation = when (orient) {
            "portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose { a?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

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
                Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = insetTop(8)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RoundChromeButton(onBack) { Text("\u2039", color = Color.White, fontSize = 30.sp) }
                Spacer(Modifier.weight(1f))
                val here = loc()
                val marked = bookmarks.any { sameSpot(it.location, here) }
                RoundChromeButton({
                    val existing = bookmarks.firstOrNull { sameSpot(it.location, here) }
                    if (existing != null) bookmarks.remove(existing)
                    else bookmarks.add(0, Bookmark(here, label(), System.currentTimeMillis()))
                    store.saveBookmarks(book.id, bookmarks.toList())
                }) { Icon(Icons.Filled.Star, contentDescription = "Bookmark", tint = if (marked) Color(0xFFFF6B81) else Color.White) }
            }
        }

        AnimatedVisibility(
            visible = chrome,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(), exit = fadeOut(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                if (panelOpen) ReaderSettingsPanel(settings) { panelOpen = false }
                Column(
                    Modifier.fillMaxWidth().background(Color(0xFF050505)).padding(horizontal = 20.dp).padding(top = 8.dp),
                ) { bottom() }
                Column(Modifier.background(Color(0xFF050505)).padding(bottom = insetBottom())) {
                    ReaderTabBar(
                        settingsOpen = panelOpen, canSearch = onSearch != null,
                        onContents = { sheet = 1 },
                        onSettings = { panelOpen = !panelOpen },
                        onSearch = { sheet = 3 },
                        onMore = { sheet = 10 },
                    )
                }
            }
        }
    }

    if (sheet == 10) {
        KoMenu(
            palette = palette, book = book, settings = settings, store = store,
            hasContents = contents.isNotEmpty(), canSearch = onSearch != null, highlights = highlights,
            hasHistory = history.isNotEmpty(), progress = progress(), label = label(),
            autoSecs = autoSecs, canAuto = onTurn != null, canSeek = onSeek != null,
            onAuto = { autoSecs = it },
            open = { sheet = it },
            onClose = { sheet = 0 },
            onBack = onBack,
            onPrev = {
                val l = history.removeAt(history.size - 1)
                sheet = 0
                onGoto(l)
            },
            onSeek = { f -> history.add(loc()); onSeek?.invoke(f) },
        )
    }
    if (sheet == 1) {
        ModalBottomSheet(onDismissRequest = { sheet = 0 }) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(horizontal = 24.dp)) {
                if (contents.isNotEmpty()) {
                    item { Text("Contents", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp)) }
                    items(contents) { c ->
                        Text(
                            c.title, style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth().clickable { sheet = 0; goto(c.loc) }.padding(vertical = 10.dp),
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
                                modifier = Modifier.weight(1f).clickable { sheet = 0; goto(b.location) }.padding(vertical = 8.dp),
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
                }
                item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
                item { Text("Highlights", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp)) }
                if (highlights.isEmpty()) {
                    item { Text("None yet. Press and hold a word in the text, drag, then choose Highlight.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 24.dp)) }
                } else {
                    items(highlights.toList()) { h ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(
                                h.text, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().clickable { sheet = 0; goto("o:${h.chapter}:${h.start}") },
                            )
                            if (h.note.isNotBlank()) {
                                Text(h.note, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
                            }
                            Row {
                                Text(
                                    if (h.note.isBlank()) "Add note" else "Edit note", style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.clickable { noteFor = h }.padding(vertical = 8.dp, horizontal = 4.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    "Delete", style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.clickable { onHighlightEdit(h, null) }.padding(vertical = 8.dp, horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
    if (sheet == 3 && onSearch != null) {
        ModalBottomSheet(onDismissRequest = { sheet = 0 }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Text("Search in book", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        modifier = Modifier.weight(1f), label = { Text("Word or phrase") },
                    )
                    TextButton(onClick = {
                        val q = query.trim()
                        if (q.length >= 2) {
                            searching = true
                            scope.launch {
                                results = withContext(Dispatchers.IO) { onSearch(q) }
                                searching = false
                            }
                        }
                    }) { Text("Search") }
                }
                val r = results
                if (searching) {
                    Text("Searching\u2026", modifier = Modifier.padding(top = 12.dp))
                } else if (r != null) {
                    if (r.isEmpty()) Text("No matches.", modifier = Modifier.padding(top = 12.dp))
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                        items(r) { hit ->
                            Text(
                                hit.title, style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.fillMaxWidth().clickable { sheet = 0; goto(hit.loc) }.padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    noteFor?.let { h ->
        var text by remember(h.id) { mutableStateOf(h.note) }
        AlertDialog(
            onDismissRequest = { noteFor = null },
            title = { Text("Note") },
            text = { OutlinedTextField(text, { text = it }, minLines = 3) },
            confirmButton = { TextButton(onClick = { onHighlightEdit(h, text.trim()); noteFor = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { noteFor = null }) { Text("Cancel") } },
        )
    }
    if (sheet == 2) {
        ModalBottomSheet(onDismissRequest = { sheet = 0 }) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ReaderSettingsBody(settings)
                Text(
                    "Left edge: slide up or down to change brightness.",
                    style = MaterialTheme.typography.bodySmall,
                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderSettingsBody(settings: AppSettings) {
    Text("Reading", style = MaterialTheme.typography.titleMedium)
    OptionRow(
        "Text size",
        listOf("A\u2212" to -1, "${settings.readerSize}" to 0, "A+" to 1),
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
    val fonts = org.mirrorlibrary.app.data.FontStore.list(androidx.compose.ui.platform.LocalContext.current)
    if (fonts.isNotEmpty()) {
        OptionRow("Your fonts", fonts.map { it.substringBeforeLast('.') to "f:$it" }, settings.readerFont) {
            settings.updateReader(font = it)
        }
    }
    OptionRow("Bold text", listOf("On" to true, "Off" to false), settings.flag("bold", false)) { settings.putFlag("bold", it) }
    OptionRow("Justify", listOf("On" to true, "Off" to false), settings.flag("justify", true)) { settings.putFlag("justify", it) }
    OptionRow("Hyphenation", listOf("On" to true, "Off" to false), settings.flag("hyphen", true)) { settings.putFlag("hyphen", it) }
    OptionRow(
        "Background",
        listOf("Theme" to "theme", "White" to "white", "Sepia" to "sepia", "Grey" to "grey", "Black" to "black"),
        settings.readerBg,
    ) { settings.updateReader(bg = it) }
    Text("Controls", style = MaterialTheme.typography.titleMedium)
    OptionRow("Page turn effect", listOf("Slide" to "slide", "Page flip" to "flip", "Fade" to "fade", "None" to "none"), settings.opt("anim", "slide")) { settings.putOpt("anim", it) }
    OptionRow("Tap zones", listOf("Normal" to "normal", "Inverted" to "inverted"), settings.opt("tap", "normal")) { settings.putOpt("tap", it) }
    OptionRow("Swipe to turn page", listOf("On" to true, "Off" to false), settings.flag("swipe", true)) { settings.putFlag("swipe", it) }
    OptionRow("Volume keys turn page", listOf("On" to true, "Off" to false), settings.flag("vol", true)) { settings.putFlag("vol", it) }
    OptionRow("Comics: right to left", listOf("On" to true, "Off" to false), settings.flag("rtl", false)) { settings.putFlag("rtl", it) }
    OptionRow("Footer", listOf("On" to true, "Off" to false), settings.flag("footer", true)) { settings.putFlag("footer", it) }
    OptionRow("Orientation", listOf("Auto" to "auto", "Portrait" to "portrait", "Landscape" to "landscape"), settings.opt("orient", "auto")) { settings.putOpt("orient", it) }
}

@Composable
private fun KoItem(text: String, sub: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val t = LocalMirrorTheme.current
    Column(
        Modifier.fillMaxWidth().then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 12.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = if (enabled) t.onSurface else t.onSurface.copy(alpha = 0.35f))
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = t.onSurface.copy(alpha = 0.6f))
    }
    HorizontalDivider(color = t.onSurface.copy(alpha = 0.18f))
}

private fun fmtTime(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun KoMenu(
    palette: ReaderPalette, book: BookEntity, settings: AppSettings, store: ReadingStore,
    hasContents: Boolean, canSearch: Boolean, highlights: List<Highlight>,
    hasHistory: Boolean, progress: Float, label: String,
    autoSecs: Int, canAuto: Boolean, canSeek: Boolean,
    onAuto: (Int) -> Unit, open: (Int) -> Unit, onClose: () -> Unit, onBack: () -> Unit,
    onPrev: () -> Unit, onSeek: (Float) -> Unit,
) {
    val t = LocalMirrorTheme.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var gotoDialog by remember { mutableStateOf(false) }
    var gotoVal by remember { mutableFloatStateOf(progress) }
    var dictDialog by remember { mutableStateOf(false) }
    var dictWord by remember { mutableStateOf("") }
    var dictResult by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    val tabs = listOf("Navigation", "Settings", "Tools", "Search", "Library")

    fun web(url: String) {
        try {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
        }
    }

    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                tabs.forEachIndexed { i, name ->
                    Column(Modifier.clickable { tab = i }.padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            name, style = MaterialTheme.typography.titleSmall,
                            color = if (tab == i) t.gold else t.onSurface.copy(alpha = 0.7f),
                        )
                        Box(Modifier.padding(top = 4.dp).height(2.dp).width(28.dp).background(if (tab == i) t.gold else Color.Transparent))
                    }
                }
            }
            HorizontalDivider(color = t.onSurface.copy(alpha = 0.3f))
            Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(bottom = 28.dp)) {
                when (tab) {
                    0 -> {
                        KoItem("Table of contents", if (hasContents) null else "This file has none", hasContents) { open(1) }
                        KoItem("Bookmarks", "${store.bookmarks(book.id).size} saved") { open(1) }
                        KoItem("Highlights and notes", "${highlights.size} saved") { open(1) }
                        KoItem("Go to position", label, canSeek) { gotoVal = progress; gotoDialog = true }
                        KoItem(
                            if (autoSecs > 0) "Autoturn: every $autoSecs s (tap to change)" else "Autoturn: off",
                            "Turns the page for you while you read", canAuto,
                        ) { onAuto(when (autoSecs) { 0 -> 15; 15 -> 30; 30 -> 60; else -> 0 }) }
                        KoItem("Go back to previous location", null, hasHistory) { onPrev() }
                    }
                    1 -> {
                        val night = settings.readerBg == "black"
                        KoItem("Night mode: " + if (night) "on" else "off", "Pure black page") {
                            settings.updateReader(bg = if (night) "theme" else "black")
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { ReaderSettingsBody(settings) }
                    }
                    2 -> {
                        val secs = store.seconds(book.id)
                        KoItem("Reading statistics", "This book: ${fmtTime(secs)} · Today: ${fmtTime(store.daySeconds(0))} · ${(progress * 100).toInt()}% read") { }
                        KoItem("Export highlights", "${highlights.size} to share as text", highlights.isNotEmpty()) {
                            val body = book.title + "\n\n" + highlights.joinToString("\n\n") { "\u201C" + it.text + "\u201D" + if (it.note.isNotBlank()) "\n— " + it.note else "" }
                            val i = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, body)
                            context.startActivity(android.content.Intent.createChooser(i, "Share highlights").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        KoItem("Book info", listOf(book.author, book.format.uppercase(), book.publisher).filter { it.isNotBlank() }.joinToString(" · ")) { }
                    }
                    3 -> {
                        KoItem("Search in book", null, canSearch) { open(3) }
                        KoItem("Dictionary lookup", "Your offline dictionaries") { dictResult = null; dictDialog = true }
                        KoItem("Wikipedia lookup", "Opens your browser") { dictWord = ""; web("https://en.wikipedia.org/wiki/Special:Search") }
                        KoItem("Wiktionary", "Opens your browser") { web("https://en.wiktionary.org/") }
                    }
                    else -> {
                        KoItem("Back to library") { onClose(); onBack() }
                    }
                }
            }
        }
    }

    if (gotoDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { gotoDialog = false },
            title = { Text("Go to position") },
            text = {
                Column {
                    Text("${(gotoVal * 100).toInt()}%")
                    androidx.compose.material3.Slider(value = gotoVal, onValueChange = { gotoVal = it })
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { gotoDialog = false; onClose(); onSeek(gotoVal) }) { Text("Go") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { gotoDialog = false }) { Text("Cancel") } },
        )
    }
    if (dictDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { dictDialog = false },
            title = { Text("Dictionary") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    androidx.compose.material3.OutlinedTextField(dictWord, { dictWord = it }, singleLine = true, label = { Text("Word") })
                    val r = dictResult
                    if (r != null) {
                        if (r.isEmpty()) Text("Not found.", Modifier.padding(top = 10.dp))
                        r.forEach { (n, d) ->
                            Text(n, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 10.dp))
                            Text(d, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    dictResult = org.mirrorlibrary.app.data.Dictionaries.lookup(context, dictWord)
                }) { Text("Look up") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { dictDialog = false }) { Text("Close") } },
        )
    }
}
