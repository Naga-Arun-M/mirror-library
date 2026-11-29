package org.mirrorlibrary.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.MirrorTheme
import org.mirrorlibrary.app.ui.theme.allThemes

@Composable
internal fun SettingsRow(title: String, subtitle: String, onClick: (() -> Unit)?) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(shape)
            .background(t.surface.copy(alpha = 0.85f))
            .border(1.dp, t.gold.copy(alpha = 0.3f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = t.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim)
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit, onAppearance: () -> Unit, onPermissions: () -> Unit,
    onAddBooks: () -> Unit, onDictionaries: () -> Unit, onFonts: () -> Unit, onStats: () -> Unit, onCatalogs: () -> Unit,
) {
    val t = LocalMirrorTheme.current
    Box(Modifier.fillMaxSize().background(screenBrush())) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = insetTop(64), bottom = insetBottom(32)),
        ) {
            item {
                Text("SETTINGS", style = MaterialTheme.typography.labelLarge, color = t.gold)
                Spacer(Modifier.height(8.dp))
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = t.onSurface)
                Spacer(Modifier.height(18.dp))
            }
            item { SettingsRow("Appearance", "Themes, bright mode", onAppearance) }
            item { SettingsRow("Add books", "Files, folders, links and catalogs", onAddBooks) }
            item { SettingsRow("Online catalogs", "Project Gutenberg, Standard Ebooks, your own OPDS", onCatalogs) }
            item { SettingsRow("Reading statistics", "Time read, books finished", onStats) }
            item { SettingsRow("Dictionaries", "Offline StarDict lookup", onDictionaries) }
            item { SettingsRow("Fonts", "Add your own reading fonts", onFonts) }
            item { SettingsRow("Files and permissions", "What the app can and cannot access", onPermissions) }
            item { SettingsRow("About", "The Mirror Library 0.6. Reader ideas from KOReader. Open source, no tracking.", null) }
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(8)))
    }
}

@Composable
fun AppearanceScreen(vm: LibraryViewModel, onBack: () -> Unit) {
    val t = LocalMirrorTheme.current
    val settings = vm.settings
    Box(Modifier.fillMaxSize().background(screenBrush())) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = insetTop(64), bottom = insetBottom(32)),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                Column {
                    Text("APPEARANCE", style = MaterialTheme.typography.labelLarge, color = t.gold)
                    Spacer(Modifier.height(8.dp))
                    Text("Themes", style = MaterialTheme.typography.headlineMedium, color = t.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Pick a theme. Bright mode, in the side menu, switches to Paper Sun.",
                        style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim,
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            items(allThemes, key = { it.id }) { th ->
                ThemeTile(th, selected = if (settings.bright) th.id == "paper_sun" else settings.themeId == th.id) {
                    settings.setTheme(th.id)
                    settings.updateBright(false)
                }
            }
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(8)))
    }
}

@Composable
private fun ThemeTile(th: MirrorTheme, selected: Boolean, onClick: () -> Unit) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.fillMaxWidth().height(132.dp).clip(shape)
            .background(th.skyTop)
            .border(if (selected) 2.5.dp else 1.dp, if (selected) t.gold else t.onSurface.copy(alpha = 0.2f), shape)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.align(Alignment.TopEnd).padding(14.dp).size(22.dp).clip(CircleShape).background(th.gold))
        Text(
            th.name, style = MaterialTheme.typography.labelLarge, color = th.onSurface,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
        )
    }
}

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val t = LocalMirrorTheme.current
    Box(Modifier.fillMaxSize().background(screenBrush())) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = insetTop(64), bottom = insetBottom(32)),
        ) {
            item {
                Text("FILES AND PERMISSIONS", style = MaterialTheme.typography.labelLarge, color = t.gold)
                Spacer(Modifier.height(8.dp))
                Text("Your files stay yours", style = MaterialTheme.typography.headlineMedium, color = t.onSurface)
                Spacer(Modifier.height(18.dp))
            }
            item { SettingsRow("Storage", "No blanket access. When you add books, you pick files or a folder in the system picker, and the app sees only what you choose.", null) }
            item { SettingsRow("Internet", "Not used yet. When the built-in browser arrives it will be the only feature that connects, and it will say so.", null) }
            item { SettingsRow("Tracking", "None. No analytics, no ads, no accounts.", null) }
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(8)))
    }
}
