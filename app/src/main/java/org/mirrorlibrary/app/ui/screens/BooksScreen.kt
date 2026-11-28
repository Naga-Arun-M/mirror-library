package org.mirrorlibrary.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.BookEntity
import org.mirrorlibrary.app.data.BookRole
import org.mirrorlibrary.app.ui.scene.Scene
import org.mirrorlibrary.app.ui.scene.sceneFor
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

private fun roleOf(b: BookEntity) = runCatching { BookRole.valueOf(b.role) }.getOrDefault(BookRole.UNREVIEWED)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BooksScreen(vm: LibraryViewModel, subId: Long, onBack: () -> Unit) {
    val t = LocalMirrorTheme.current
    val sub by remember(subId) { vm.subsection(subId) }.collectAsStateWithLifecycle(initialValue = null)
    val books by remember(subId) { vm.books(subId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var info by remember { mutableStateOf<BookEntity?>(null) }

    Box(Modifier.fillMaxSize().background(screenBrush())) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = insetBottom(32))) {
            item {
                Box(Modifier.fillMaxWidth().height(190.dp)) {
                    sub?.let { Scene(sceneFor(it.sectionId), Modifier.matchParentSize()) }
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to t.skyTop)))
                    Text(
                        sub?.title.orEmpty(), style = MaterialTheme.typography.headlineMedium, color = t.onSurface,
                        modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }
            items(books, key = { it.id }) { b -> BookRow(b) { info = b } }
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(8)))
    }

    info?.let { b ->
        ModalBottomSheet(onDismissRequest = { info = null }, containerColor = t.surface, contentColor = t.onSurface) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = insetBottom(28)), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RolePill(roleOf(b))
                Text(b.title, style = MaterialTheme.typography.headlineMedium, color = t.onSurface)
                Text(b.author, style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim, fontStyle = FontStyle.Italic)
                GoldLabel("Why it sits here")
                Text(b.why, style = MaterialTheme.typography.bodyLarge, color = t.onSurface)
            }
        }
    }
}

@Composable
private fun BookRow(b: BookEntity, onInfo: () -> Unit) {
    val t = LocalMirrorTheme.current
    val role = roleOf(b)
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .alpha(if (role == BookRole.SET_ASIDE) 0.5f else 1f)
            .clip(shape).background(t.surface.copy(alpha = 0.8f))
            .border(1.dp, t.gold.copy(alpha = 0.25f), shape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Cover placeholder: a gold-edged spine until real covers are extracted on import.
        Box(
            Modifier.size(width = 46.dp, height = 66.dp).clip(RoundedCornerShape(4.dp))
                .background(Brush.verticalGradient(listOf(t.skyMid, t.skyTop)))
                .border(1.dp, t.gold.copy(alpha = 0.6f), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) { Text(b.title.take(1), style = MaterialTheme.typography.titleLarge, color = t.gold) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(b.title, style = MaterialTheme.typography.bodyLarge, color = t.onSurface)
            Text(b.author, style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RolePill(role)
                Box(Modifier.weight(1f).height(2.dp).background(t.gold.copy(alpha = 0.2f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(b.progress.coerceIn(0f, 1f)).background(t.gold))
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(34.dp).clip(CircleShape).border(1.dp, t.gold.copy(alpha = 0.6f), CircleShape).clickable(onClick = onInfo),
            contentAlignment = Alignment.Center,
        ) { Text("i", style = MaterialTheme.typography.titleMedium, color = t.gold) }
    }
}
