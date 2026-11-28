package org.mirrorlibrary.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

private class Row3(val tradition: String, val witness: String, val veil: String, val crossing: String)

private val rows = listOf(
    Row3("Vedanta", "Atman, the witness; Turiya", "Maya", "Jnana, knowing the Self"),
    Row3("Sankhya / Yoga", "Purusha", "Prakriti and the gunas", "Viveka, samadhi"),
    Row3("Hermetic", "Nous", "Fate and the planetary spheres", "Gnosis of oneself; ascent"),
    Row3("Kabbalah", "The divine spark; Ein Sof", "The broken vessels; the shells", "Return up the Tree"),
    Row3("Gnostic", "The spark", "The Demiurge and the archons", "Gnosis"),
    Row3("Imagination", "I AM", "The state one believes", "The assumption of the wish fulfilled"),
    Row3("Physics (interpretive)", "The observer", "The explicate order", "Participation; wholeness"),
)

@Composable
fun ThroughLineScreen(onBack: () -> Unit) {
    val t = LocalMirrorTheme.current
    Box(Modifier.fillMaxSize().background(screenBrush())) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = insetTop(64), bottom = insetBottom(32)),
        ) {
            item {
                Text("THE THROUGH-LINE", style = MaterialTheme.typography.labelLarge, color = t.gold)
                Spacer(Modifier.height(8.dp))
                Text("Three Questions", style = MaterialTheme.typography.headlineMedium, color = t.onSurface)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Who is the one that sees? What veils it? How does one cross? The words change; the shape of the answer is strikingly steady. Read the table not as proof that they are the same, but as a map of where each language puts the same door.",
                    style = MaterialTheme.typography.bodyMedium, color = t.onSurface.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("Tradition", "Witness", "Veil", "Crossing").forEach {
                        Text(it.uppercase(), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = t.gold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(t.gold.copy(alpha = 0.4f)))
            }
            items(rows, key = { it.tradition }) { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
                    Text(r.tradition, Modifier.weight(1f).padding(end = 6.dp), style = MaterialTheme.typography.titleMedium, color = t.onSurface)
                    Text(r.witness, Modifier.weight(1f).padding(end = 6.dp), style = MaterialTheme.typography.bodySmall, color = t.onSurface)
                    Text(r.veil, Modifier.weight(1f).padding(end = 6.dp), style = MaterialTheme.typography.bodySmall, color = t.onSurface)
                    Text(r.crossing, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = t.onSurface)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(t.gold.copy(alpha = 0.15f)))
            }
            item {
                Spacer(Modifier.height(24.dp))
                Text(
                    "“The eye cannot see itself, so it made a mirror.” The library is the mirror.",
                    style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim, fontStyle = FontStyle.Italic,
                )
            }
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(8)))
    }
}
