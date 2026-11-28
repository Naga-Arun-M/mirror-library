package org.mirrorlibrary.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.BookEntity
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookDetailsScreen(vm: LibraryViewModel, bookId: Long, onBack: () -> Unit) {
    val t = LocalMirrorTheme.current
    val context = LocalContext.current
    val book by remember(bookId) { vm.book(bookId) }.collectAsStateWithLifecycle(initialValue = null)
    val shelves by vm.shelves.collectAsStateWithLifecycle()
    val onShelves by remember(bookId) { vm.shelfIds(bookId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var editing by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(screenBrush())) {
        val b = book
        if (b != null) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(top = insetTop(64), bottom = insetBottom(32)),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CoverArt(b, Modifier.width(120.dp).height(180.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(b.title, style = MaterialTheme.typography.headlineSmall, color = t.onSurface)
                        if (b.author.isNotBlank()) {
                            Text(b.author, style = MaterialTheme.typography.bodyLarge, color = t.onSurfaceDim)
                        }
                        Text(b.format.uppercase(), style = MaterialTheme.typography.labelMedium, color = t.gold)
                    }
                }
                PillButton("Read", filled = true, onClick = {
                    Toast.makeText(context, "The reader arrives in the next update", Toast.LENGTH_SHORT).show()
                })

                GoldLabel("About")
                Text(
                    b.description.ifBlank { "No summary yet." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (b.description.isBlank()) t.onSurfaceDim else t.onSurface,
                )
                val cats = b.categories.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (cats.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in cats) SmallTag(c, false) {}
                    }
                }

                GoldLabel("Details")
                DetailLine("Language", b.language)
                DetailLine("Publisher", b.publisher)
                DetailLine("ISBN", b.isbn)

                GoldLabel("Shelves")
                if (shelves.isEmpty()) {
                    Text("Create a shelf from the home screen first.", style = MaterialTheme.typography.bodySmall, color = t.onSurfaceDim)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (s in shelves) {
                            val on = s.id in onShelves
                            SmallTag(s.name, on) { vm.toggleShelf(b.id, s.id, !on) }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                PillButton("Edit details", filled = false, onClick = { editing = true })
                PillButton("Remove from library", filled = false, onClick = { removing = true })
            }
            if (editing) EditDetailsDialog(b, onSave = { vm.saveDetails(it) }, onDismiss = { editing = false })
            if (removing) {
                AlertDialog(
                    onDismissRequest = { removing = false },
                    title = { Text("Remove this book?") },
                    text = { Text("The copy inside Mirror Library is deleted. The original file on your phone is not touched.") },
                    confirmButton = {
                        TextButton(onClick = { removing = false; vm.deleteBook(b); onBack() }) { Text("Remove") }
                    },
                    dismissButton = { TextButton(onClick = { removing = false }) { Text("Cancel") } },
                )
            }
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(12)))
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    if (value.isBlank()) return
    val t = LocalMirrorTheme.current
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim, modifier = Modifier.width(100.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = t.onSurface)
    }
}

@Composable
private fun SmallTag(label: String, selected: Boolean, onClick: () -> Unit) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.clip(shape)
            .background(if (selected) t.gold else t.skyTop.copy(alpha = 0.55f))
            .border(1.dp, if (selected) t.gold else t.onSurface.copy(alpha = 0.25f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) t.skyTop else t.onSurface)
    }
}

@Composable
private fun EditDetailsDialog(book: BookEntity, onSave: (BookEntity) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(book.title) }
    var author by remember { mutableStateOf(book.author) }
    var summary by remember { mutableStateOf(book.description) }
    var cats by remember { mutableStateOf(book.categories) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit details") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(author, { author = it }, label = { Text("Author") }, singleLine = true)
                OutlinedTextField(cats, { cats = it }, label = { Text("Categories (comma separated)") }, singleLine = true)
                OutlinedTextField(summary, { summary = it }, label = { Text("Summary") }, minLines = 3)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    book.copy(
                        title = title.trim().ifEmpty { book.title },
                        author = author.trim(),
                        categories = cats.trim(),
                        description = summary.trim(),
                    )
                )
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
