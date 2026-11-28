package org.mirrorlibrary.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

@Composable
fun screenBrush(): Brush {
    val t = LocalMirrorTheme.current
    return Brush.verticalGradient(listOf(t.skyTop, t.skyTop, t.skyMid.copy(alpha = 0.6f), t.skyTop))
}

@Composable
fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalMirrorTheme.current
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(t.skyTop.copy(alpha = 0.55f))
            .border(1.dp, t.gold.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = t.onSurface) }
}

@Composable
fun GoldLabel(text: String, modifier: Modifier = Modifier) {
    val t = LocalMirrorTheme.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = t.gold)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f).height(1.dp).background(t.gold.copy(alpha = 0.35f)))
    }
}

@Composable
fun insetTop(extra: Int = 0) = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + extra.dp

@Composable
fun insetBottom(extra: Int = 0) = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + extra.dp
