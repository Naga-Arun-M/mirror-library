package org.mirrorlibrary.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

/**
 * The scene behind the glass, drawn once more (static) inside each panel and blurred.
 * Provided by the screen that owns a full-window background. Null means plain tinted glass.
 */
val LocalBackdrop = compositionLocalOf<(@Composable () -> Unit)?> { null }

/** Matte frosted glass: blurred copy of the backdrop, a flat tint, and a hairline edge. No gloss. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    blurRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val t = LocalMirrorTheme.current
    val backdrop = LocalBackdrop.current
    var pos by remember { mutableStateOf(Offset.Zero) }
    var root by remember { mutableStateOf(IntSize.Zero) }
    Box(
        modifier
            .clip(shape)
            .onGloballyPositioned { c ->
                pos = c.positionInRoot()
                root = c.findRootCoordinates().size
            },
    ) {
        if (backdrop != null && root.width > 0 && root.height > 0) {
            Box(
                Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(Constraints.fixed(root.width, root.height))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(-pos.x.roundToInt(), -pos.y.roundToInt())
                        }
                    }
                    .blur(blurRadius),
            ) { backdrop() }
        }
        Box(Modifier.matchParentSize().background(t.surface.copy(alpha = if (t.light) 0.55f else 0.42f)))
        Box(Modifier.matchParentSize().border(1.dp, t.onSurface.copy(alpha = 0.16f), shape))
        content()
    }
}
