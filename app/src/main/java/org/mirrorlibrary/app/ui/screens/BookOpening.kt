package org.mirrorlibrary.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

/**
 * The cover of the library swings open on its spine, revealing the home screen underneath.
 * Plays once per launch.
 */
@Composable
fun BookOpening(onFinished: () -> Unit) {
    val t = LocalMirrorTheme.current
    val angle = remember { Animatable(0f) }
    val density = LocalDensity.current.density

    LaunchedEffect(Unit) {
        delay(700)
        angle.animateTo(-105f, tween(1600, easing = CubicBezierEasing(0.55f, 0f, 0.25f, 1f)))
        onFinished()
    }

    val a = angle.value
    val fade = (1f - ((-a - 50f) / 50f)).coerceIn(0f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                transformOrigin = TransformOrigin(0f, 0.5f)
                rotationY = a
                cameraDistance = 16f * density
                alpha = fade
            }
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1130), Color(0xFF151B4A), Color(0xFF0B1130)))),
    ) {
        // spine
        Box(
            Modifier.fillMaxHeight().width(14.dp)
                .background(Brush.horizontalGradient(listOf(Color(0xFF05081C), Color(0xFF1A2052)))),
        )
        // gold frame
        Box(
            Modifier.fillMaxSize().padding(start = 30.dp, end = 22.dp, top = 56.dp, bottom = 56.dp)
                .border(1.5.dp, t.gold.copy(alpha = 0.75f), RoundedCornerShape(6.dp)),
        )
        Column(
            Modifier.fillMaxSize().padding(horizontal = 40.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.size(150.dp)) {
                val r = size.minDimension * 0.34f
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(t.moon, r, c)
                drawArc(
                    t.gold, 24f, 318f, false,
                    Offset(c.x - r * 1.25f, c.y - r * 1.25f), Size(r * 2.5f, r * 2.5f),
                    style = Stroke(width = r * 0.09f, cap = StrokeCap.Round),
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "THE MIRROR LIBRARY", style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFF1E8CF), textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "A READER'S ATLAS", style = MaterialTheme.typography.labelSmall,
                color = t.gold, textAlign = TextAlign.Center,
            )
        }
    }
}
