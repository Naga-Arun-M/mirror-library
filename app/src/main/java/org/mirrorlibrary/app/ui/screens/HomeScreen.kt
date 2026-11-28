package org.mirrorlibrary.app.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.SectionEntity
import org.mirrorlibrary.app.ui.scene.Scene
import org.mirrorlibrary.app.ui.scene.sceneFor
import org.mirrorlibrary.app.ui.theme.CrimsonPro
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.ShipporiMincho

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    vm: LibraryViewModel,
    sharedScope: SharedTransitionScope,
    animScope: AnimatedVisibilityScope,
    onOpenSection: (String) -> Unit,
    onThroughLine: () -> Unit,
) {
    val sections by vm.sections.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val t = LocalMirrorTheme.current
    Box(Modifier.fillMaxSize().background(screenBrush())) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = insetTop(20), bottom = insetBottom(32)),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("A READER'S ATLAS", style = MaterialTheme.typography.labelSmall, color = t.onSurfaceDim)
                    Spacer(Modifier.height(10.dp))
                    Text("THE MIRROR LIBRARY", style = MaterialTheme.typography.displayLarge, color = t.onSurface, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text("Mind · Reality · Gnosis · The Hidden Tradition", style = MaterialTheme.typography.bodyMedium, color = t.onSurface.copy(alpha = 0.85f))
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "The three questions",
                        style = MaterialTheme.typography.labelLarge, color = t.gold,
                        modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, t.gold.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .clickable(onClick = onThroughLine).padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            items(sections, key = { it.id }) { s ->
                SectionCard(s, counts[s.id] ?: 0, sharedScope, animScope) { onOpenSection(s.id) }
            }
        }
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
