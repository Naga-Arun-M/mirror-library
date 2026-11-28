package org.mirrorlibrary.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.AppSettings
import org.mirrorlibrary.app.data.BookHit
import org.mirrorlibrary.app.data.SectionEntity
import org.mirrorlibrary.app.ui.scene.Motif
import org.mirrorlibrary.app.ui.scene.Scene
import org.mirrorlibrary.app.ui.scene.SceneSpec
import org.mirrorlibrary.app.ui.scene.sceneFor
import org.mirrorlibrary.app.ui.theme.CrimsonPro
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.ShipporiMincho

private val HomeScene = SceneSpec(
    seed = 42, moonX = 0.5f, moonY = 0.20f, moonR = 0.24f, ring = true,
    motif = Motif.TORII, ridgeHeight = 0.13f, stars = 130,
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    vm: LibraryViewModel,
    sharedScope: SharedTransitionScope,
    animScope: AnimatedVisibilityScope,
    onOpenSection: (String) -> Unit,
    onOpenSub: (Long) -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
    onThroughLine: () -> Unit,
) {
    val sections by vm.sections.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val t = LocalMirrorTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()
    val hits by remember(q) {
        val f: Flow<List<BookHit>> = if (q.isEmpty()) flowOf(emptyList()) else vm.search(q)
        f
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val sectionHits = remember(q, sections) {
        if (q.isEmpty()) emptyList() else sections.filter { it.title.contains(q, ignoreCase = true) }
    }
    val backdrop: @Composable () -> Unit = remember { { Scene(HomeScene, Modifier.fillMaxSize(), animated = false) } }
    val comingSoon = { msg: String -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }

    CompositionLocalProvider(LocalBackdrop provides backdrop) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                DrawerSheet(
                    settings = vm.settings,
                    onProfile = { scope.launch { drawerState.close() }; onProfile() },
                    onAddFiles = { comingSoon("Importing files arrives in the next update") },
                    onSettings = { scope.launch { drawerState.close() }; onSettings() },
                    onThroughLine = { scope.launch { drawerState.close() }; onThroughLine() },
                )
            },
        ) {
            Box(Modifier.fillMaxSize().background(t.skyTop)) {
                Scene(HomeScene, Modifier.fillMaxSize())
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = insetTop(12), bottom = insetBottom(32)),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        }
                    }
                    if (q.isEmpty()) {
                        items(sections, key = { it.id }) { s ->
                            SectionCard(s, counts[s.id] ?: 0, sharedScope, animScope) { onOpenSection(s.id) }
                        }
                    } else {
                        items(sectionHits, key = { "s-" + it.id }) { s ->
                            ResultRow(title = s.title, subtitle = "Area ${s.numeral}") { onOpenSection(s.id) }
                        }
                        items(hits, key = { "b-" + it.id }) { b ->
                            ResultRow(title = b.title, subtitle = b.author) { onOpenSub(b.subsectionId) }
                        }
                        item {
                            ResultRow(
                                title = "Search online for “$q”",
                                subtitle = "The built-in browser is coming soon",
                            ) { comingSoon("Online search arrives with the built-in browser") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(title: String, subtitle: String, onClick: () -> Unit) {
    val t = LocalMirrorTheme.current
    GlassPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = t.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim)
        }
    }
}

@Composable
private fun DrawerSheet(
    settings: AppSettings,
    onProfile: () -> Unit,
    onAddFiles: () -> Unit,
    onSettings: () -> Unit,
    onThroughLine: () -> Unit,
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
                DrawerItem("The three questions", onThroughLine) { Text("\u2736", color = t.gold) }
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SectionCard(
    s: SectionEntity,
    bookCount: Int,
    sharedScope: SharedTransitionScope,
    animScope: AnimatedVisibilityScope,
    onClick: () -> Unit,
) {
    val t = LocalMirrorTheme.current
    var p by remember { mutableFloatStateOf(0f) }
    val screenH = LocalConfiguration.current.screenHeightDp * LocalDensity.current.density
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier.fillMaxWidth().height(200.dp).clip(shape)
            .border(1.dp, t.gold.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick),
    ) {
        with(sharedScope) {
            Scene(
                sceneFor(s.id),
                Modifier.matchParentSize()
                    .sharedElement(rememberSharedContentState("scene-${s.id}"), animScope)
                    .onGloballyPositioned { c ->
                        val cy = c.positionInWindow().y + c.size.height / 2f
                        p = ((cy - screenH / 2f) / (screenH / 2f)).coerceIn(-1f, 1f)
                    },
                parallax = { p },
            )
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(0.45f to Color.Transparent, 1f to t.skyTop.copy(alpha = 0.88f))
            )
        )
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text("AREA ${s.numeral}", style = MaterialTheme.typography.labelSmall, color = t.gold)
            Spacer(Modifier.height(4.dp))
            Text(s.title, style = MaterialTheme.typography.titleLarge, color = t.onSurface)
            Spacer(Modifier.height(2.dp))
            Text("$bookCount ${if (bookCount == 1) "book" else "books"}", style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim)
        }
        Text(
            s.kanji, color = t.onSurface.copy(alpha = 0.9f), fontFamily = ShipporiMincho,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
        )
    }
}
