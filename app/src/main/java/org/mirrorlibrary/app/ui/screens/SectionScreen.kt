package org.mirrorlibrary.app.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.ui.scene.Scene
import org.mirrorlibrary.app.ui.scene.sceneFor
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.ShipporiMincho

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SectionScreen(
    vm: LibraryViewModel,
    sectionId: String,
    sharedScope: SharedTransitionScope,
    animScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onOpenSub: (Long) -> Unit,
) {
    val t = LocalMirrorTheme.current
    val section by remember(sectionId) { vm.section(sectionId) }.collectAsStateWithLifecycle(initialValue = null)
    val subs by remember(sectionId) { vm.subsections(sectionId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val subCounts by remember(sectionId) { vm.subsectionCounts(sectionId) }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val s = section

    Box(Modifier.fillMaxSize().background(screenBrush())) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = insetBottom(32))) {
            item {
                Box(Modifier.fillMaxWidth().height(330.dp)) {
                    with(sharedScope) {
                        Scene(
                            sceneFor(sectionId),
                            Modifier.matchParentSize().sharedElement(rememberSharedContentState("scene-$sectionId"), animScope),
                        )
                    }
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(0.5f to Color.Transparent, 1f to t.skyTop)
                        )
                    )
                    if (s != null) {
                        Text(
                            s.kanji, fontFamily = ShipporiMincho, color = t.onSurface.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = insetTop(12), end = 20.dp),
                        )
                        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Text("AREA ${s.numeral}", style = MaterialTheme.typography.labelSmall, color = t.gold)
                            Spacer(Modifier.height(4.dp))
                            Text(s.title, style = MaterialTheme.typography.headlineMedium, color = t.onSurface)
                        }
                    }
                }
            }
            if (s != null) {
                item {
                    Text(
                        s.tagline, style = MaterialTheme.typography.bodyLarge, color = t.onSurface.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                item { Column { Spacer(Modifier.height(14.dp)); GoldLabel("Shelves", Modifier.padding(horizontal = 20.dp)) } }
                items(subs, key = { it.id }) { sub ->
                    val n = subCounts[sub.id] ?: 0
                    val shape = RoundedCornerShape(16.dp)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(shape).background(t.surface.copy(alpha = 0.8f))
                            .border(1.dp, t.gold.copy(alpha = 0.3f), shape)
                            .clickable { onOpenSub(sub.id) }.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(sub.title, style = MaterialTheme.typography.titleMedium, color = t.onSurface, modifier = Modifier.weight(1f))
                        Text("$n", style = MaterialTheme.typography.titleMedium, color = t.gold)
                    }
                }
                item { Column { Spacer(Modifier.height(20.dp)); GoldLabel("What this area asks", Modifier.padding(horizontal = 20.dp)) } }
                item {
                    Text(s.asks, style = MaterialTheme.typography.bodyMedium, color = t.onSurface.copy(alpha = 0.9f), modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                }
                item { Column { Spacer(Modifier.height(12.dp)); GoldLabel("Key terms", Modifier.padding(horizontal = 20.dp)) } }
                items(s.keyTerms.lines().filter { it.contains('|') }, key = { it }) { line ->
                    val (term, def) = line.split('|', limit = 2)
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Text(term, style = MaterialTheme.typography.titleMedium, color = t.onSurface)
                        Text(def, style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim)
                    }
                }
                item { Column { Spacer(Modifier.height(12.dp)); GoldLabel("Faces", Modifier.padding(horizontal = 20.dp)) } }
                item {
                    Text(s.faces, style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                }
            }
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(8)))
    }
}
