package org.mirrorlibrary.app.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.*
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

@Composable
private fun ExtraFrame(label: String, title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    val t = LocalMirrorTheme.current
    Box(Modifier.fillMaxSize().background(screenBrush())) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = insetTop(64), bottom = insetBottom(32)),
        ) {
            item {
                Text(label, style = MaterialTheme.typography.labelLarge, color = t.gold)
                Spacer(Modifier.height(8.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium, color = t.onSurface)
                Spacer(Modifier.height(18.dp))
            }
            content()
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(8)))
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit) {
    val t = LocalMirrorTheme.current
    Box(
        Modifier.padding(vertical = 6.dp).clip(RoundedCornerShape(50)).background(t.surface)
            .clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
    ) { Text(text, color = t.gold, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun DictionariesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val t = LocalMirrorTheme.current
    var names by remember { mutableStateOf(Dictionaries.names(context)) }
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) scope.launch {
            val n = withContext(Dispatchers.IO) { Dictionaries.import(context, uris) }
            names = Dictionaries.names(context)
            Toast.makeText(context, if (n > 0) "Added $n dictionary" else "Nothing added", Toast.LENGTH_SHORT).show()
        }
    }
    ExtraFrame("DICTIONARIES", "Dictionaries", onBack) {
        item {
            Text(
                "Offline StarDict dictionaries. Pick a .zip, or the .ifo, .idx and .dict.dz files together. " +
                    "Select a word while reading and tap Look up.",
                style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim,
            )
            Spacer(Modifier.height(10.dp))
            PillButton("Add dictionary") { pick.launch(arrayOf("*/*")) }
        }
        items(names.size) { i ->
            SettingsRow(names[i], "Tap to remove") {
                Dictionaries.delete(context, names[i])
                names = Dictionaries.names(context)
            }
        }
    }
}

@Composable
fun FontsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val t = LocalMirrorTheme.current
    var names by remember { mutableStateOf(FontStore.list(context)) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        val n = FontStore.import(context, uris)
        names = FontStore.list(context)
        if (n > 0) Toast.makeText(context, "Added $n font", Toast.LENGTH_SHORT).show()
    }
    ExtraFrame("FONTS", "Fonts", onBack) {
        item {
            Text(
                "Add .ttf, .otf or .woff fonts. They show up in the Aa sheet while reading.",
                style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim,
            )
            Spacer(Modifier.height(10.dp))
            PillButton("Add fonts") { pick.launch(arrayOf("*/*")) }
        }
        items(names.size) { i ->
            SettingsRow(names[i].substringBeforeLast('.'), "Tap to remove") {
                FontStore.delete(context, names[i])
                names = FontStore.list(context)
            }
        }
    }
}

private fun fmt(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

@Composable
fun StatsScreen(vm: LibraryViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val t = LocalMirrorTheme.current
    val store = remember { ReadingStore(context) }
    val books by vm.books.collectAsState()
    val list = books ?: emptyList()
    val perBook = list.map { it to store.seconds(it.id) }.filter { it.second > 0 }.sortedByDescending { it.second }
    val days = (6 downTo 0).map { store.daySeconds(it) }
    val maxDay = maxOf(1L, days.maxOrNull() ?: 1L)
    val finished = list.count { it.progress >= 0.98f }
    ExtraFrame("STATISTICS", "Reading statistics", onBack) {
        item {
            SettingsRow("Total reading time", fmt(store.totalSeconds()), null)
            SettingsRow("Books finished", "$finished of ${list.size}", null)
            SettingsRow("Today", fmt(days.last()), null)
            Spacer(Modifier.height(12.dp))
            Text("Last 7 days", style = MaterialTheme.typography.titleMedium, color = t.onSurface)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                days.forEach { d ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight(maxOf(0.03f, d.toFloat() / maxDay))
                            .clip(RoundedCornerShape(6.dp)).background(t.gold.copy(alpha = if (d > 0) 0.85f else 0.25f)),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("By book", style = MaterialTheme.typography.titleMedium, color = t.onSurface)
            Spacer(Modifier.height(6.dp))
        }
        items(perBook.size) { i ->
            val (b, s) = perBook[i]
            SettingsRow(b.title, "${fmt(s)} · ${(b.progress * 100).toInt()}%", null)
        }
    }
}

@Composable
fun OpdsScreen(vm: LibraryViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val t = LocalMirrorTheme.current
    val scope = rememberCoroutineScope()
    val stack = remember { mutableStateListOf<String>() }
    var feed by remember { mutableStateOf<OpdsFeed?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var custom by remember { mutableStateOf(vm.settings.opt("opds_custom", "")) }
    var adding by remember { mutableStateOf(false) }
    var newUrl by remember { mutableStateOf("") }

    fun load(url: String, push: Boolean) {
        scope.launch {
            busy = true
            error = null
            try {
                val f = withContext(Dispatchers.IO) { Opds.fetch(url) }
                feed = f
                if (push) stack.add(url)
            } catch (e: Exception) {
                error = "Could not load that catalog. Check your connection."
            }
            busy = false
        }
    }

    fun back() {
        if (stack.size > 1) {
            stack.removeAt(stack.size - 1)
            load(stack.last(), false)
        } else if (stack.size == 1) {
            stack.clear()
            feed = null
        } else onBack()
    }

    val cur = feed
    ExtraFrame("ONLINE CATALOGS", cur?.title?.ifBlank { null } ?: "Online catalogs", { back() }) {
        if (cur == null) {
            item {
                Text(
                    "Free libraries over OPDS. The network is used only here, only when you open a catalog. Nothing is tracked.",
                    style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim,
                )
                Spacer(Modifier.height(10.dp))
            }
            val all = Opds.defaults + custom.split("\n").filter { it.isNotBlank() }.map { it to it }
            items(all.size) { i -> SettingsRow(all[i].first, all[i].second, { load(all[i].second, true) }) }
            item { PillButton("Add catalog address") { adding = true } }
        } else {
            val tmpl = cur.searchTemplate
            if (tmpl != null) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true, label = { Text("Search") })
                    TextButton(onClick = { if (query.isNotBlank()) load(tmpl.replace("{searchTerms}", Uri.encode(query.trim())), true) }) { Text("Go") }
                }
            }
            items(cur.entries.size) { i ->
                val e = cur.entries[i]
                val canGet = e.downloads.isNotEmpty()
                SettingsRow(
                    e.title.ifBlank { "Untitled" },
                    if (canGet) (if (e.author.isNotBlank()) e.author + " · " else "") + "Tap to add to your library" else e.author.ifBlank { "Browse" },
                ) {
                    if (canGet) {
                        scope.launch {
                            busy = true
                            val f = withContext(Dispatchers.IO) {
                                try {
                                    Opds.download(e, File(context.cacheDir, "opds"))
                                } catch (ex: Exception) {
                                    null
                                }
                            }
                            busy = false
                            if (f != null) vm.importDownloaded(f)
                            else Toast.makeText(context, "Could not download that book", Toast.LENGTH_SHORT).show()
                        }
                    } else e.navUrl?.let { load(it, true) }
                }
            }
            val nx = cur.next
            if (nx != null) item { PillButton("Next page") { load(nx, true) } }
        }
        if (busy) item { Text("Loading…", color = t.onSurfaceDim, modifier = Modifier.padding(8.dp)) }
        error?.let { msg -> item { Text(msg, color = t.onSurfaceDim, modifier = Modifier.padding(8.dp)) } }
    }
    if (adding) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Catalog address") },
            text = { OutlinedTextField(newUrl, { newUrl = it }, singleLine = true, label = { Text("https://…") }) },
            confirmButton = {
                TextButton(onClick = {
                    val u = newUrl.trim()
                    if (u.startsWith("http")) {
                        custom = (custom + "\n" + u).trim()
                        vm.settings.putOpt("opds_custom", custom)
                    }
                    newUrl = ""
                    adding = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AddBooksScreen(vm: LibraryViewModel, onBack: () -> Unit, onCatalogs: () -> Unit) {
    val context = LocalContext.current
    val t = LocalMirrorTheme.current
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var help by remember { mutableStateOf(false) }
    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        vm.importFiles(uris)
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) vm.importFolder(uri)
    }
    ExtraFrame("ADD BOOKS", "Add books", onBack) {
        item {
            OutlinedTextField(
                link, { link = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Paste a link to a book file") },
            )
            TextButton(onClick = {
                val u = link.trim()
                if (u.startsWith("http")) {
                    scope.launch {
                        val f = withContext(Dispatchers.IO) {
                            try {
                                Opds.downloadUrl(u, File(context.cacheDir, "opds"))
                            } catch (e: Exception) {
                                null
                            }
                        }
                        if (f != null) {
                            vm.importDownloaded(f)
                            link = ""
                        } else Toast.makeText(context, "That link is not a book file I can open", Toast.LENGTH_SHORT).show()
                    }
                }
            }) { Text("Download") }
            Spacer(Modifier.height(6.dp))
        }
        item { SettingsRow("From files", "Pick books from your phone") { pickFiles.launch(arrayOf("*/*")) } }
        item { SettingsRow("From a folder", "Add everything inside a folder") { pickFolder.launch(null) } }
        item { SettingsRow("Book catalogs", "Free libraries: Gutenberg, Standard Ebooks, your own") { onCatalogs() } }
        item { SettingsRow("How to add books", if (help) "Tap to close" else "Tap to read") { help = !help } }
        if (help) item {
            Text(
                "Copy books to your phone from a computer with USB or any file manager, or download them in your browser. " +
                    "Then use From files or From a folder. Books are copied into the app, so you can delete the originals.\n\n" +
                    "Supported: EPUB, PDF, FB2, CBZ comics, TXT, MD and HTML.",
                style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim, modifier = Modifier.padding(8.dp),
            )
        }
    }
}
