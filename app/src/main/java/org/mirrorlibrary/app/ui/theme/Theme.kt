package org.mirrorlibrary.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import org.mirrorlibrary.app.R

/** A theme is data: a palette that the scenes, reader and Material scheme all read from. */
data class MirrorTheme(
    val id: String,
    val name: String,
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val moon: Color,
    val moonShade: Color,
    val gold: Color,
    val ridges: List<Color>,
    val waveBase: Color,
    val waveLine: Color,
    val torii: Color,
    val star: Color,
    val mist: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceDim: Color,
    val lotus: Color,
)

val BlueMoon = MirrorTheme(
    id = "blue_moon",
    name = "Blue Moon",
    skyTop = Color(0xFF0A0F2E),
    skyMid = Color(0xFF1A1E5A),
    skyBottom = Color(0xFF3C3B8C),
    moon = Color(0xFFF6EAAA),
    moonShade = Color(0xFFD7C47C),
    gold = Color(0xFFC9A24A),
    ridges = listOf(Color(0xFF4A4C98), Color(0xFF2E3074), Color(0xFF181B4E), Color(0xFF0E1236)),
    waveBase = Color(0xFF0E2147),
    waveLine = Color(0xFF3E6E9E),
    torii = Color(0xFFC23B32),
    star = Color(0xFFF7F0D0),
    mist = Color(0x33B9B8E8),
    surface = Color(0xFF10163F),
    onSurface = Color(0xFFF1E8CF),
    onSurfaceDim = Color(0xFFA9A8C8),
    lotus = Color(0xFFE8A0BF),
)

val LocalMirrorTheme = staticCompositionLocalOf { BlueMoon }

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun variable(res: Int, vararg weights: Int) = FontFamily(
    weights.map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    }
)

val Cinzel = variable(R.font.cinzel, 400, 600, 700)
val CrimsonPro = variable(R.font.crimson_pro, 300, 400, 600)
val ShipporiMincho = FontFamily(Font(R.font.shippori_mincho))

private fun typography(): Typography {
    val body = TextStyle(fontFamily = CrimsonPro, fontWeight = FontWeight.Normal)
    val head = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.SemiBold)
    return Typography(
        displayLarge = head.copy(fontSize = 34.sp, letterSpacing = 4.sp),
        headlineMedium = head.copy(fontSize = 24.sp, letterSpacing = 2.sp),
        titleLarge = head.copy(fontSize = 20.sp, letterSpacing = 1.5.sp),
        titleMedium = head.copy(fontSize = 16.sp, letterSpacing = 1.sp),
        bodyLarge = body.copy(fontSize = 18.sp, lineHeight = 26.sp),
        bodyMedium = body.copy(fontSize = 16.sp, lineHeight = 22.sp),
        bodySmall = body.copy(fontSize = 14.sp, lineHeight = 19.sp),
        labelLarge = head.copy(fontSize = 12.sp, letterSpacing = 2.sp),
        labelSmall = head.copy(fontSize = 10.sp, letterSpacing = 1.8.sp),
    )
}

@Composable
fun MirrorLibraryTheme(theme: MirrorTheme = BlueMoon, content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = theme.gold,
        onPrimary = theme.skyTop,
        background = theme.skyTop,
        onBackground = theme.onSurface,
        surface = theme.surface,
        onSurface = theme.onSurface,
        surfaceVariant = theme.surface,
        onSurfaceVariant = theme.onSurfaceDim,
        outline = theme.gold.copy(alpha = 0.5f),
    )
    CompositionLocalProvider(LocalMirrorTheme provides theme) {
        MaterialTheme(colorScheme = scheme, typography = typography(), content = content)
    }
}
