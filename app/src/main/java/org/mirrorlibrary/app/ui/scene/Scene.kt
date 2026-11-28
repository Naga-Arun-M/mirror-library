package org.mirrorlibrary.app.ui.scene

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.MirrorTheme

enum class Motif { NONE, TORII, WANDERER, LOTUS, SEFIROT, LIGHT_COLUMN, RINGS }

/** Describes one ink-wash scene. Everything is drawn procedurally from this and the active theme. */
data class SceneSpec(
    val seed: Int,
    val moonX: Float,
    val moonY: Float,
    val moonR: Float,
    val ring: Boolean = true,
    val spark: Boolean = false,
    val motif: Motif = Motif.NONE,
    val ridgeHeight: Float = 0.16f,
    val dunes: Boolean = false,
    val stars: Int = 70,
)

fun sceneFor(sectionId: String): SceneSpec = when (sectionId) {
    "mind" -> SceneSpec(1, 0.30f, 0.34f, 0.20f, motif = Motif.WANDERER)
    "physics" -> SceneSpec(2, 0.80f, 0.24f, 0.10f, ring = false, stars = 150)
    "imagination" -> SceneSpec(3, 0.50f, 0.50f, 0.24f, ridgeHeight = 0.08f)
    "vedanta" -> SceneSpec(4, 0.72f, 0.28f, 0.14f, ridgeHeight = 0.26f)
    "yoga" -> SceneSpec(5, 0.50f, 0.28f, 0.16f, ridgeHeight = 0.09f, motif = Motif.LOTUS)
    "hermetic" -> SceneSpec(6, 0.50f, 0.34f, 0.22f)
    "kabbalah" -> SceneSpec(7, 0.84f, 0.18f, 0.08f, ring = false, motif = Motif.SEFIROT)
    "gnostic" -> SceneSpec(8, 0.50f, 0.34f, 0.045f, ring = false, spark = true, motif = Motif.RINGS, ridgeHeight = 0.06f, stars = 30)
    "scripture" -> SceneSpec(9, 0.20f, 0.22f, 0.09f, ring = false, motif = Motif.LIGHT_COLUMN, dunes = true, stars = 130)
    else -> SceneSpec(10, 0.28f, 0.30f, 0.16f, motif = Motif.TORII)
}

private const val TWO_PI = (2 * PI).toFloat()

private class Star(val x: Float, val y: Float, val r: Float, val off: Float)

/**
 * @param parallax returns -1..1; read only while drawing, so scrolling never recomposes.
 */
@Composable
fun Scene(spec: SceneSpec, modifier: Modifier = Modifier, animated: Boolean = true, parallax: () -> Float = { 0f }) {
    val t = LocalMirrorTheme.current
    val inf = rememberInfiniteTransition(label = "scene")
    val phaseState: State<Float> = if (animated) inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(90_000, easing = LinearEasing)), label = "phase",
    ) else remember { mutableFloatStateOf(0.25f) }
    val phase by phaseState
    val twState: State<Float> = if (animated) inf.animateFloat(
        initialValue = 0f, targetValue = TWO_PI,
        animationSpec = infiniteRepeatable(tween(7_000, easing = LinearEasing)), label = "twinkle",
    ) else remember { mutableFloatStateOf(1.2f) }
    val tw by twState
    val stars = remember(spec.seed, spec.stars) {
        val rnd = Random(spec.seed * 131)
        List(spec.stars) { Star(rnd.nextFloat(), rnd.nextFloat() * 0.62f, 0.5f + rnd.nextFloat() * 1.3f, rnd.nextFloat() * TWO_PI) }
    }
    Canvas(modifier.clipToBounds()) {
        val p = parallax().coerceIn(-1f, 1f)
        drawSky(t)
        drawStars(t, stars, tw, p)
        if (spec.motif == Motif.LIGHT_COLUMN) drawLightColumn(t, tw)
        if (spec.motif == Motif.SEFIROT) drawSefirot(t, tw, p)
        if (spec.spark) drawSpark(t, spec, tw, p) else drawMoon(t, spec, p)
        if (spec.motif == Motif.RINGS) drawRings(t, spec, tw, p)
        for (i in 0..2) {
            drawRidge(i, spec, p, t.ridges[i])
            drawMist(i, t, phase)
        }
        drawRidge(3, spec, p, t.ridges[3])
        if (spec.motif == Motif.TORII) drawTorii(t, p)
        if (spec.motif == Motif.WANDERER) drawWanderer(t, p)
        drawWaves(t, phase, p)
        if (spec.motif == Motif.LOTUS) drawLotus(t, tw)
    }
}

private fun DrawScope.drawSky(t: MirrorTheme) {
    drawRect(Brush.verticalGradient(listOf(t.skyTop, t.skyMid, t.skyBottom)))
}

private fun DrawScope.drawStars(t: MirrorTheme, stars: List<Star>, tw: Float, p: Float) {
    val w = size.width
    val h = size.height
    for (s in stars) {
        val a = 0.3f + 0.7f * (0.5f + 0.5f * sin(tw + s.off))
        drawCircle(t.star.copy(alpha = a), radius = s.r.dp.toPx() * 0.7f, center = Offset(s.x * w + p * w * 0.01f, s.y * h))
    }
}

private fun DrawScope.drawMoon(t: MirrorTheme, spec: SceneSpec, p: Float) {
    val w = size.width
    val h = size.height
    val r = min(w, h * 1.6f) * spec.moonR
    val c = Offset(w * spec.moonX + p * w * 0.02f, h * spec.moonY)
    drawCircle(Brush.radialGradient(listOf(t.moon.copy(alpha = 0.28f), Color.Transparent), center = c, radius = r * 2.6f), radius = r * 2.6f, center = c)
    drawCircle(t.moon, r, c)
    val rnd = Random(spec.seed + 7)
    repeat(6) {
        val a = rnd.nextFloat() * TWO_PI
        val d = rnd.nextFloat() * r * 0.65f
        drawCircle(t.moonShade.copy(alpha = 0.35f), r * (0.08f + rnd.nextFloat() * 0.13f), Offset(c.x + cos(a) * d, c.y + sin(a) * d))
    }
    if (spec.ring) {
        val rr = r * 1.22f
        drawArc(
            color = t.gold, startAngle = 24f, sweepAngle = 318f, useCenter = false,
            topLeft = Offset(c.x - rr, c.y - rr), size = Size(rr * 2, rr * 2),
            style = Stroke(width = r * 0.08f, cap = StrokeCap.Round),
        )
        val ro = r * 1.38f
        drawCircle(t.gold.copy(alpha = 0.35f), ro, c, style = Stroke(1.dp.toPx()))
    }
}

private fun DrawScope.drawSpark(t: MirrorTheme, spec: SceneSpec, tw: Float, p: Float) {
    val w = size.width
    val h = size.height
    val r = min(w, h * 1.6f) * spec.moonR * (1f + 0.12f * sin(tw))
    val c = Offset(w * spec.moonX + p * w * 0.02f, h * spec.moonY)
    drawCircle(Brush.radialGradient(listOf(t.moon.copy(alpha = 0.55f), Color.Transparent), center = c, radius = r * 7f), radius = r * 7f, center = c)
    drawCircle(t.moon, r, c)
}

private fun DrawScope.drawRings(t: MirrorTheme, spec: SceneSpec, tw: Float, p: Float) {
    val w = size.width
    val h = size.height
    val base = min(w, h * 1.6f) * spec.moonR
    val c = Offset(w * spec.moonX + p * w * 0.02f, h * spec.moonY)
    for (k in 1..5) {
        drawCircle(t.gold.copy(alpha = 0.55f / k), base * (1.8f + k * 1.3f), c, style = Stroke(1.dp.toPx()))
    }
    for (i in 0 until 28) {
        val a = i * TWO_PI / 28f
        val len = h * (0.5f + 0.1f * sin(tw + i))
        drawLine(
            t.gold.copy(alpha = 0.10f), c, Offset(c.x + cos(a) * len, c.y + sin(a) * len), strokeWidth = 1.dp.toPx(),
        )
    }
}

private fun DrawScope.drawLightColumn(t: MirrorTheme, tw: Float) {
    val w = size.width
    val h = size.height
    val cw = w * (0.05f + 0.004f * sin(tw))
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, t.gold.copy(alpha = 0.55f), t.moon.copy(alpha = 0.9f)), startY = 0f, endY = h * 0.7f),
        topLeft = Offset(w * 0.55f - cw / 2, 0f), size = Size(cw, h * 0.7f),
    )
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, t.gold.copy(alpha = 0.14f)), startY = 0f, endY = h * 0.7f),
        topLeft = Offset(w * 0.55f - cw * 2.2f, 0f), size = Size(cw * 4.4f, h * 0.7f),
    )
}

private val sefirot = listOf(
    0.5f to 0.0f, 0.8f to 0.15f, 0.2f to 0.15f, 0.8f to 0.4f, 0.2f to 0.4f,
    0.5f to 0.5f, 0.8f to 0.7f, 0.2f to 0.7f, 0.5f to 0.8f, 0.5f to 1.0f,
)
private val paths = listOf(
    0 to 1, 0 to 2, 1 to 2, 1 to 3, 2 to 4, 1 to 5, 2 to 5, 3 to 4, 3 to 5, 4 to 5,
    3 to 6, 4 to 7, 5 to 6, 5 to 7, 5 to 8, 6 to 7, 6 to 8, 7 to 8, 8 to 9, 6 to 9, 7 to 9,
)

private fun DrawScope.drawSefirot(t: MirrorTheme, tw: Float, p: Float) {
    val w = size.width
    val h = size.height
    val s = h * 0.62f
    val ox = w * 0.40f - s * 0.25f + p * w * 0.015f
    val oy = h * 0.06f
    fun pt(i: Int) = Offset(ox + sefirot[i].first * s * 0.5f, oy + sefirot[i].second * s)
    for ((a, b) in paths) drawLine(t.gold.copy(alpha = 0.32f), pt(a), pt(b), strokeWidth = 1.dp.toPx())
    for (i in sefirot.indices) {
        val glow = 0.7f + 0.3f * sin(tw + i)
        drawCircle(t.gold.copy(alpha = 0.18f * glow), s * 0.05f, pt(i))
        drawCircle(t.gold.copy(alpha = 0.9f), s * 0.022f, pt(i))
    }
}

private fun DrawScope.ridgeY(i: Int, spec: SceneSpec, u: Float, p: Float): Float {
    val h = size.height
    val base = h * (0.60f + 0.075f * i)
    val amp = h * spec.ridgeHeight * (1f - 0.18f * i)
    val f = if (spec.dunes) 0.45f else 1f
    val uu = u + p * 0.03f * (i + 1)
    return base - amp * (0.55f + 0.30f * sin(uu * 6f * f + spec.seed * 0.7f + i * 1.9f) + 0.15f * sin(uu * 15f * f + i * 3.1f + spec.seed))
}

private fun DrawScope.drawRidge(i: Int, spec: SceneSpec, p: Float, color: Color) {
    val w = size.width
    val h = size.height
    val path = Path()
    path.moveTo(0f, h)
    val steps = 56
    for (s in 0..steps) {
        val u = s / steps.toFloat()
        path.lineTo(u * w, ridgeY(i, spec, u, p))
    }
    path.lineTo(w, h)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawMist(i: Int, t: MirrorTheme, phase: Float) {
    val w = size.width
    val h = size.height
    val y = h * (0.60f + 0.075f * i) - h * 0.04f
    val startX = -w + ((phase * (2 + i)) % 1f) * 2f * w
    drawRect(
        Brush.horizontalGradient(listOf(Color.Transparent, t.mist, Color.Transparent), startX = startX, endX = startX + w),
        topLeft = Offset(0f, y), size = Size(w, h * 0.12f),
    )
}

private fun DrawScope.drawTorii(t: MirrorTheme, p: Float) {
    val w = size.width
    val h = size.height
    val s = h * 0.30f
    val cx = w * 0.74f + p * w * 0.03f
    val baseY = h * 0.86f
    val post = s * 0.07f
    val half = s * 0.36f
    drawRect(t.torii, Offset(cx - half, baseY - s), Size(post, s))
    drawRect(t.torii, Offset(cx + half - post, baseY - s), Size(post, s))
    drawRect(t.torii, Offset(cx - half - post * 2.2f, baseY - s - post * 0.4f), Size((half + post * 2.2f) * 2, post * 1.1f))
    drawRect(t.torii, Offset(cx - half, baseY - s * 0.78f), Size(half * 2, post * 0.8f))
}

private fun DrawScope.drawWanderer(t: MirrorTheme, p: Float) {
    val w = size.width
    val h = size.height
    val s = h * 0.20f
    val x = w * 0.18f + p * w * 0.03f
    val y = h * 0.86f
    val c = t.ridges[3]
    val hat = Path().apply {
        moveTo(x - s * 0.42f, y - s * 0.62f); lineTo(x, y - s * 0.98f); lineTo(x + s * 0.42f, y - s * 0.62f); close()
    }
    drawPath(hat, c)
    val body = Path().apply {
        moveTo(x - s * 0.22f, y - s * 0.62f); lineTo(x + s * 0.22f, y - s * 0.62f)
        lineTo(x + s * 0.34f, y); lineTo(x - s * 0.34f, y); close()
    }
    drawPath(body, c)
    drawLine(c, Offset(x + s * 0.42f, y - s * 0.8f), Offset(x + s * 0.42f, y), strokeWidth = 1.5f.dp.toPx())
}

private fun DrawScope.drawWaves(t: MirrorTheme, phase: Float, p: Float) {
    val w = size.width
    val h = size.height
    val r = w / 9f
    val top = h * 0.80f
    val rows = ((h - top) / (r * 0.5f)).toInt() + 2
    val drift = ((phase * 6f) % 1f) * 2f * r
    clipRect(top = top) {
        drawRect(t.waveBase, Offset(0f, top), Size(w, h - top))
        for (row in 0 until rows) {
            val shift = if (row % 2 == 1) r else 0f
            for (col in -1..10) {
                val cx = col * 2f * r + shift + drift + p * r
                val cy = top + row * r * 0.5f + sin(phase * TWO_PI * 6f + col * 0.7f) * r * 0.05f
                drawCircle(t.waveBase, r, Offset(cx, cy))
                for (k in 1..3) {
                    val rr = r * k / 3f
                    drawArc(
                        t.waveLine.copy(alpha = 0.55f), 180f, 180f, false,
                        Offset(cx - rr, cy - rr), Size(rr * 2, rr * 2), style = Stroke(1.dp.toPx()),
                    )
                }
            }
        }
        drawRect(
            Brush.verticalGradient(listOf(t.skyBottom.copy(alpha = 0.35f), Color.Transparent), startY = top, endY = top + (h - top) * 0.5f),
            Offset(0f, top), Size(w, h - top),
        )
    }
}

private fun DrawScope.drawLotus(t: MirrorTheme, tw: Float) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.93f
    val pw = w * 0.05f
    val ph = h * 0.16f
    drawCircle(Brush.radialGradient(listOf(t.lotus.copy(alpha = 0.35f), Color.Transparent), center = Offset(cx, cy), radius = ph * 2.2f), ph * 2.2f, Offset(cx, cy))
    for (ang in listOf(-64f, -32f, 32f, 64f, 0f)) {
        rotate(ang, pivot = Offset(cx, cy)) {
            drawOval(t.lotus.copy(alpha = 0.88f), Offset(cx - pw / 2, cy - ph), Size(pw, ph))
        }
    }
    val rip = (tw / TWO_PI)
    for (k in 0..2) {
        val f = (rip + k / 3f) % 1f
        drawOval(
            t.waveLine.copy(alpha = 0.5f * (1f - f)), Offset(cx - ph * (0.6f + f * 1.6f), cy - ph * 0.12f * (0.6f + f)),
            Size(ph * (1.2f + f * 3.2f), ph * 0.24f * (0.6f + f)), style = Stroke(1.dp.toPx()),
        )
    }
}
