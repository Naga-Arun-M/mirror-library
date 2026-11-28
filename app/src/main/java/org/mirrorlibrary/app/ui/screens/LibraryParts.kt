package org.mirrorlibrary.app.ui.screens

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mirrorlibrary.app.data.AppSettings
import org.mirrorlibrary.app.data.BookEntity
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

private object CoverCache {
    val cache = LruCache<String, ImageBitmap>(32)
}

@Composable
fun rememberCover(path: String?): ImageBitmap? {
    if (path == null) return null
    val state = produceState<ImageBitmap?>(initialValue = CoverCache.cache.get(path), path) {
        if (value == null) {
            val bmp = withContext(Dispatchers.IO) {
                try {
                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                } catch (e: Exception) {
                    null
                }
            }
            if (bmp != null) CoverCache.cache.put(path, bmp)
            value = bmp
        }
    }
    return state.value
}

/** The book's cover, or a quiet placeholder with its initial. */
@Composable
fun CoverArt(book: BookEntity, modifier: Modifier = Modifier) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(10.dp)
    val img = rememberCover(book.coverPath)
    Box(
        modifier.clip(shape).border(1.dp, t.onSurface.copy(alpha = 0.18f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (img != null) {
            Image(img, contentDescription = book.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(
                Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(t.skyMid, t.skyBottom))),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        book.title.trim().take(1).uppercase().ifEmpty { "?" },
                        style = MaterialTheme.typography.headlineLarge,
                        color = t.gold,
                    )
                    Text(book.format.uppercase(), style = MaterialTheme.typography.labelSmall, color = t.onSurfaceDim)
                }
            }
        }
    }
}

@Composable
fun BookCard(book: BookEntity, settings: AppSettings, grid: Boolean, onClick: () -> Unit) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(16.dp)
    val showCover = settings.displayOn("cover")
    val showAuthor = settings.displayOn("author") && book.author.isNotBlank()
    val showSummary = settings.displayOn("summary") && book.description.isNotBlank()
    val showCategory = settings.displayOn("category") && book.categories.isNotBlank()
    val showProgress = settings.displayOn("progress") && book.progress > 0f
    val showFormat = settings.displayOn("format")

    @Composable
    fun Texts(titleLines: Int) {
        Text(book.title, style = MaterialTheme.typography.titleSmall, color = t.onSurface, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
        if (showAuthor) {
            Text(book.author, style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (showCategory) {
            Text(book.categories, style = MaterialTheme.typography.labelSmall, color = t.gold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (showSummary) {
            Text(book.description, style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim, maxLines = if (grid) 3 else 2, overflow = TextOverflow.Ellipsis)
        }
        if (showFormat) {
            Text(book.format.uppercase(), style = MaterialTheme.typography.labelSmall, color = t.onSurfaceDim)
        }
        if (showProgress) {
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(t.onSurface.copy(alpha = 0.15f))) {
                Box(Modifier.fillMaxWidth(book.progress.coerceIn(0f, 1f)).fillMaxHeight().background(t.gold))
            }
        }
    }

    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(t.skyTop.copy(alpha = 0.62f))
            .border(1.dp, t.onSurface.copy(alpha = 0.14f), shape)
            .clickable(onClick = onClick),
    ) {
        if (grid) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (showCover) {
                    CoverArt(book, Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                    Spacer(Modifier.height(6.dp))
                }
                Texts(2)
            }
        } else {
            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (showCover) CoverArt(book, Modifier.width(64.dp).height(96.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { Texts(2) }
            }
        }
    }
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text("Name") })
        },
        confirmButton = { TextButton(onClick = { onSave(text); onDismiss() }) { Text("Save") } },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = { onDelete(); onDismiss() }) { Text("Delete") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
