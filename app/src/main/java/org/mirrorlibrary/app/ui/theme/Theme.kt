package org.mirrorlibrary.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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
    val light: Boolean = false,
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
fun MirrorLibraryTheme(theme: MirrorTheme, content: @Composable () -> Unit) {
    val scheme = if (theme.light) {
        lightColorScheme(
            primary = theme.gold, onPrimary = theme.skyTop,
            background = theme.skyTop, onBackground = theme.onSurface,
            surface = theme.surface, onSurface = theme.onSurface,
            surfaceVariant = theme.surface, onSurfaceVariant = theme.onSurfaceDim,
            outline = theme.gold.copy(alpha = 0.5f),
        )
    } else {
        darkColorScheme(
            primary = theme.gold, onPrimary = theme.skyTop,
            background = theme.skyTop, onBackground = theme.onSurface,
            surface = theme.surface, onSurface = theme.onSurface,
            surfaceVariant = theme.surface, onSurfaceVariant = theme.onSurfaceDim,
            outline = theme.gold.copy(alpha = 0.5f),
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = theme.light
                controller.isAppearanceLightNavigationBars = theme.light
            }
        }
    }
    CompositionLocalProvider(LocalMirrorTheme provides theme) {
        MaterialTheme(colorScheme = scheme, typography = typography(), content = content)
    }
}
