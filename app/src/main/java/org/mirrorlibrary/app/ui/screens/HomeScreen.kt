package org.mirrorlibrary.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.AppSettings
import org.mirrorlibrary.app.data.ShelfEntity
import org.mirrorlibrary.app.ui.scene.Motif
import org.mirrorlibrary.app.ui.scene.Scene
import org.mirrorlibrary.app.ui.scene.SceneSpec
import org.mirrorlibrary.app.ui.theme.CrimsonPro
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

private val HomeScene = SceneSpec(
    seed = 42, moonX = 0.5f, moonY = 0.20f, moonR = 0.24f, ring = true,
    motif = Motif.TORII, ridgeHeight = 0.13f, stars = 130,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    vm: LibraryViewModel,
    onOpenBook: (Long) -> Unit,
    onRead: (Long) -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
) {
    val t = LocalMirrorTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val settings = vm.settings

    var query by rememberSaveable { mutableStateOf("") }
    var shelfId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCustomise by remember { mutableStateOf(false) }
    var newShelf by remember { mutableStateOf(false) }
    var editShelf by remember { mutableStateOf<ShelfEntity?>(null) }

    val q = query.trim()
    val allBooks by vm.books.collectAsStateWithLifecycle()
    val shelves by vm.shelves.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val shown by remember(shelfId, q) { vm.libraryFlow(shelfId, q) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        vm.importFiles(uris)
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.importFolder(uri)
    }
    val addFiles = { pickFiles.launch(arrayOf("*/*")) }
    val addFolder = { pickFolder.launch(null) }

    val backdrop: @Composable () -> Unit = remember { { Scene(HomeScene, Modifier.fillMaxSize(), animated = false) } }
    val grid = settings.displayOn("grid")

    CompositionLocalProvider(LocalBackdrop provides backdrop) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                DrawerSheet(
                    settings = settings,
                    onProfile = { scope.launch { drawerState.close() }; onProfile() },
                    onAddFiles = { scope.launch { drawerState.close() }; addFiles() },
                    onAddFolder = { scope.launch { drawerState.close() }; addFolder() },
                    onSettings = { scope.launch { drawerState.close() }; onSettings() },
                )
            },
        ) {
            Box(Modifier.fillMaxSize().background(t.skyTop)) {
                Scene(HomeScene, Modifier.fillMaxSize())
                Column(Modifier.fillMaxSize().padding(top = insetTop(12))) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassPanel(Modifier.size(48.dp), CircleShape) {
                            Box(
                                Modifier.fillMaxSize().clickable { scope.launch { drawerState.open() } },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = t.onSurface) }
                        }
                        GlassPanel(Modifier.weight(1f).height(48.dp), RoundedCornerShape(24.dp)) {
                            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = t.onSurfaceDim)
                                Spacer(Modifier.width(10.dp))
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = t.onSurface, fontFamily = CrimsonPro, fontSize = 17.sp),
                                    cursorBrush = SolidColor(t.gold),
                                    modifier = Modifier.fillMaxWidth(),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (query.isEmpty()) {
                                                Text("Search your library", color = t.onSurfaceDim, fontFamily = CrimsonPro, fontSize = 17.sp)
                                            }
                                            inner()
                                        }
                                    },
                                )
                            }
                        }
                        GlassPanel(Modifier.size(48.dp), CircleShape) {
                            Box(
                                Modifier.fillMaxSize().clickable { showCustomise = true },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Filled.Edit, contentDescription = "Customise what books show", tint = t.gold) }
                        }
                    }

                    if (allBooks?.isNotEmpty() == true || shelves.isNotEmpty()) {
                        LazyRow(
                            Modifier.padding(top = 12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item { Chip("All", shelfId == null, onClick = { shelfId = null }) }
                            items(shelves, key = { it.id }) { s ->
                                Chip(
                                    s.name, shelfId == s.id,
                                    onClick = { shelfId = s.id },
                                    onLongClick = { editShelf = s },
                                )
                            }
                            item { Chip("+ New shelf", false, onClick = { newShelf = true }) }
                        }
                    }

                    val loaded = allBooks != null
                    if (loaded && allBooks.isNullOrEmpty()) {
                        EmptyState(onAddFiles = addFiles, onAddFolder = addFolder)
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(if (grid) 2 else 1),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = insetBottom(32)),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (q.isEmpty() && shelfId == null && recent.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "continue") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        GoldLabel("Continue reading")
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            items(recent, key = { it.id }) { b ->
                                                Column(
                                                    Modifier.width(96.dp).clickable { onRead(b.id) },
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    CoverArt(b, Modifier.width(96.dp).height(144.dp))
                                                    Text(b.title, style = MaterialTheme.typography.bodySmall, color = t.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                    Text("${(b.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = t.gold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            items(shown, key = { it.id }) { b ->
                                BookCard(b, settings, grid) { onOpenBook(b.id) }
                            }
                            if (shown.isEmpty() && loaded) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Text(
                                        if (q.isNotEmpty()) "Nothing in your library matches “$q”."
                                        else "This shelf is empty. Open a book and add it to a shelf.",
                                        color = t.onSurfaceDim,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    )
                                }
                            }
                            if (q.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GlassPanel(Modifier.fillMaxWidth()) {
                                        Column(
                                            Modifier.fillMaxWidth()
                                                .clickable {
                                                    Toast.makeText(context, "Online search arrives in a later update", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 18.dp, vertical = 14.dp),
                                        ) {
                                            Text("Search online for “$q”", style = MaterialTheme.typography.bodyLarge, color = t.onSurface)
                                            Text("Coming soon", style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                vm.importStatus?.let { msg ->
                    GlassPanel(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = insetBottom(24)).padding(horizontal = 24.dp),
                        RoundedCornerShape(24.dp),
                    ) {
                        Text(msg, color = t.onSurface, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                    }
                }
            }
        }
    }

    if (showCustomise) {
        ModalBottomSheet(onDismissRequest = { showCustomise = false }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
                Text("What books show", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                for ((key, label, _) in AppSettings.displayOptions) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = settings.displayOn(key), onCheckedChange = { settings.updateDisplay(key, it) })
                    }
                }
            }
        }
    }
    if (newShelf) {
        NameDialog("New shelf", "", onSave = { vm.createShelf(it) }, onDismiss = { newShelf = false })
    }
    editShelf?.let { s ->
        NameDialog(
            "Edit shelf", s.name,
            onSave = { vm.renameShelf(s, it) },
            onDismiss = { editShelf = null },
            onDelete = {
                if (shelfId == s.id) shelfId = null
                vm.deleteShelf(s)
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.clip(shape)
            .background(if (selected) t.gold.copy(alpha = 0.9f) else t.skyTop.copy(alpha = 0.6f))
            .border(1.dp, if (selected) t.gold else t.onSurface.copy(alpha = 0.2f), shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) t.skyTop else t.onSurface)
    }
}

@Composable
private fun EmptyState(onAddFiles: () -> Unit, onAddFolder: () -> Unit) {
    val t = LocalMirrorTheme.current
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        GlassPanel(Modifier.fillMaxWidth(), RoundedCornerShape(28.dp)) {
            Column(
                Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Your library is empty", style = MaterialTheme.typography.titleLarge, color = t.onSurface, textAlign = TextAlign.Center)
                Text(
                    "Add EPUB, PDF or text files from your phone. Titles, authors and covers are read from the files themselves, offline.",
                    style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                PillButton("Add books", filled = true, onClick = onAddFiles)
                PillButton("Add a folder", filled = false, onClick = onAddFolder)
            }
        }
    }
}

@Composable
fun PillButton(label: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier.fillMaxWidth().clip(shape)
            .background(if (filled) t.gold else Color.Transparent)
            .border(1.dp, t.gold, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (filled) t.skyTop else t.gold)
    }
}

@Composable
private fun DrawerSheet(
    settings: AppSettings,
    onProfile: () -> Unit,
    onAddFiles: () -> Unit,
    onAddFolder: () -> Unit,
    onSettings: () -> Unit,
) {
    val t = LocalMirrorTheme.current
    ModalDrawerSheet(
        drawerShape = RectangleShape,
        drawerContainerColor = Color.Transparent,
        drawerTonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        GlassPanel(
            Modifier.width(300.dp).fillMaxHeight(),
            RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = insetTop(28), bottom = insetBottom(20))) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onProfile).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(settings, 52)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(settings.profileName, style = MaterialTheme.typography.titleMedium, color = t.onSurface)
                        Text("Profile", style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim)
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = t.onSurface.copy(alpha = 0.14f))
                DrawerItem("Add files", onAddFiles) { Icon(Icons.Filled.Add, null, tint = t.gold) }
                DrawerItem("Add folder", onAddFolder) { Icon(Icons.Filled.Add, null, tint = t.gold) }
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Bright mode", style = MaterialTheme.typography.bodyLarge, color = t.onSurface, modifier = Modifier.weight(1f))
                    Switch(checked = settings.bright, onCheckedChange = { settings.updateBright(it) })
                }
                HorizontalDivider(color = t.onSurface.copy(alpha = 0.14f))
                DrawerItem("Settings", onSettings) { Icon(Icons.Filled.Settings, null, tint = t.gold) }
            }
        }
    }
}

@Composable
private fun DrawerItem(label: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val t = LocalMirrorTheme.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = t.onSurface)
    }
}
