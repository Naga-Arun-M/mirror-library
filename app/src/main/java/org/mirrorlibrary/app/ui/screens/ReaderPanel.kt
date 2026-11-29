package org.mirrorlibrary.app.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.mirrorlibrary.app.data.AppSettings
import org.mirrorlibrary.app.data.FontStore
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

/** Drag up or down to set a value. Tap anywhere on it to jump. */
@Composable
private fun VTile(label: String, glyph: String, fraction: Float, live: Boolean, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val t = LocalMirrorTheme.current
    var h by remember { mutableIntStateOf(1) }
    var shown by remember(fraction) { mutableFloatStateOf(fraction) }
    val shape = RoundedCornerShape(16.dp)
    fun at(y: Float) = 1f - (y / h).coerceIn(0f, 1f)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(116.dp).clip(shape)
                .background(t.onSurface.copy(alpha = 0.07f))
                .border(1.dp, t.onSurface.copy(alpha = 0.25f), shape)
                .onSizeChanged { h = it.height.coerceAtLeast(1) }
                .pointerInput(live) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (!live) onChange(shown) },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            shown = at(change.position.y)
                            if (live) onChange(shown)
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures { o ->
                        shown = at(o.y)
                        onChange(shown)
                    }
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(shown.coerceIn(0.1f, 1f)).background(t.onSurface.copy(alpha = 0.3f)))
            Text(glyph, color = t.onSurface, fontSize = 20.sp, modifier = Modifier.padding(bottom = 10.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = t.onSurface.copy(alpha = 0.75f), textAlign = TextAlign.Center)
    }
}

@Composable
private fun ActionTile(label: String, glyph: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(64.dp).clip(shape)
                .background(if (on) t.onSurface.copy(alpha = 0.3f) else t.onSurface.copy(alpha = 0.07f))
                .border(1.dp, t.onSurface.copy(alpha = if (on) 0.6f else 0.25f), shape),
            contentAlignment = Alignment.Center,
        ) { Text(glyph, color = t.onSurface, fontSize = 22.sp) }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = t.onSurface.copy(alpha = 0.75f), textAlign = TextAlign.Center)
    }
}

@Composable
private fun Swatch(color: Color, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.height(46.dp).clip(shape).background(color)
            .border(if (selected) 3.dp else 1.dp, if (selected) t.onSurface else t.onSurface.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Text("✓", color = if (color.red + color.green + color.blue > 1.5f) Color.Black else Color.White, fontSize = 20.sp)
    }
}

@Composable
private fun PopupCard(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalMirrorTheme.current
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(t.onSurface.copy(alpha = 0.06f)).border(1.dp, t.onSurface.copy(alpha = 0.3f), shape).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = t.onSurface, textAlign = TextAlign.Center)
            Text("✕", color = t.onSurface, fontSize = 18.sp, modifier = Modifier.clickable(onClick = onClose).padding(6.dp))
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

private fun applyBrightness(view: android.view.View, v: Float) {
    val w = (view.context as? Activity)?.window ?: return
    val lp = w.attributes
    lp.screenBrightness = v.coerceIn(0.02f, 1f)
    w.attributes = lp
}

/** The eBoox-style reading settings panel. */
@Composable
fun ReaderSettingsPanel(settings: AppSettings, onCollapse: () -> Unit) {
    val t = LocalMirrorTheme.current
    val context = LocalContext.current
    val view = LocalView.current
    var popup by remember { mutableStateOf<String?>(null) }
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)

    Column(
        Modifier.fillMaxWidth().clip(shape).background(Color(0xFF0E0E0E)).border(1.dp, t.onSurface.copy(alpha = 0.2f), shape),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("SETTINGS", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = t.onSurface)
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(t.onSurface.copy(alpha = 0.1f)).clickable(onClick = onCollapse),
                contentAlignment = Alignment.Center,
            ) { Text("⌵", color = t.onSurface, fontSize = 18.sp) }
        }
        HorizontalDividerLine()
        Column(
            Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (popup) {
                "orient" -> PopupCard("ORIENTATION", { popup = null }) {
                    val cur = settings.opt("orient", "auto")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionTile("Auto-rotate", "↻", cur == "auto", Modifier.weight(1f)) { settings.putOpt("orient", "auto"); popup = null }
                        ActionTile("Portrait", "▯", cur == "portrait", Modifier.weight(1f)) { settings.putOpt("orient", "portrait"); popup = null }
                        ActionTile("Landscape", "▭", cur == "landscape", Modifier.weight(1f)) { settings.putOpt("orient", "landscape"); popup = null }
                    }
                }
                "page" -> PopupCard("PAGE CHANGE", { popup = null }) {
                    val cur = settings.opt("anim", "slide")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionTile("Turn page", "⎗", cur == "flip", Modifier.weight(1f)) { settings.putOpt("anim", "flip") }
                        ActionTile("Slide", "⇆", cur == "slide", Modifier.weight(1f)) { settings.putOpt("anim", "slide") }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionTile("Fade", "◐", cur == "fade", Modifier.weight(1f)) { settings.putOpt("anim", "fade") }
                        ActionTile("No animation", "▤", cur == "none", Modifier.weight(1f)) { settings.putOpt("anim", "none") }
                    }
                    Spacer(Modifier.height(10.dp))
                    val left = settings.opt("tap", "normal") == "inverted"
                    ActionTile("Flipping with your left hand", "✋", left, Modifier.fillMaxWidth()) {
                        settings.putOpt("tap", if (left) "normal" else "inverted")
                    }
                }
                else -> {
                    val bg = settings.readerBg
                    val dark = t.skyTop.red + t.skyTop.green + t.skyTop.blue < 1.0f
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Swatch(Color.White, bg == "white" || bg == "paper", Modifier.weight(1f)) { settings.updateReader(bg = "white") }
                        Swatch(Color(0xFFF1E4C8), bg == "sepia", Modifier.weight(1f)) { settings.updateReader(bg = "sepia") }
                        Swatch(Color(0xFF2B2D33), bg == "grey", Modifier.weight(1f)) { settings.updateReader(bg = "grey") }
                        Swatch(Color.Black, bg == "black" || (bg == "theme" && dark), Modifier.weight(1f)) { settings.updateReader(bg = "black") }
                    }

                    val fonts = remember {
                        listOf("Serif" to "serif", "Sans" to "sans", "Mono" to "mono") +
                            FontStore.list(context).map { it.substringBeforeLast('.') to "f:$it" }
                    }
                    val cur = fonts.indexOfFirst { it.second == settings.readerFont }.coerceAtLeast(0)
                    val pager = rememberPagerState(initialPage = cur) { fonts.size }
                    LaunchedEffect(pager.settledPage) {
                        val v = fonts[pager.settledPage].second
                        if (v != settings.readerFont) settings.updateReader(font = v)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Font", Modifier.width(80.dp), style = MaterialTheme.typography.titleMedium, color = t.onSurface.copy(alpha = 0.7f))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            HorizontalPager(pager, Modifier.fillMaxWidth()) { i ->
                                Text(
                                    fonts[i].first, Modifier.fillMaxWidth(), textAlign = TextAlign.End, color = t.onSurface, fontSize = 26.sp,
                                    fontFamily = when (fonts[i].second) {
                                        "sans" -> FontFamily.SansSerif
                                        "mono" -> FontFamily.Monospace
                                        else -> FontFamily.Serif
                                    },
                                    maxLines = 1,
                                )
                            }
                            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (i in fonts.indices) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(t.onSurface.copy(alpha = if (i == pager.currentPage) 1f else 0.3f)))
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        VTile("Font size", "Aa", (settings.readerSize - 12) / 24f, false, { f ->
                            settings.updateReader(size = (12 + f * 24).roundToInt().coerceIn(12, 36))
                        }, Modifier.weight(1f))
                        VTile("Margins", "↔", (settings.readerMargin - 4) / 40f, false, { f ->
                            settings.updateReader(margin = (4 + f * 40).roundToInt().coerceIn(4, 44))
                        }, Modifier.weight(1f))
                        VTile("Line spacing", "≡", (settings.readerLine - 1.2f) / 1.0f, false, { f ->
                            settings.updateReader(line = (((1.2f + f * 1.0f) * 20f).roundToInt() / 20f))
                        }, Modifier.weight(1f))
                        val cur0 = ((view.context as? Activity)?.window?.attributes?.screenBrightness ?: -1f).let { if (it < 0f) 0.5f else it }
                        VTile("Brightness", "☀", cur0, true, { f -> applyBrightness(view, f) }, Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ActionTile("Orientation", "↻", false, Modifier.weight(1f)) { popup = "orient" }
                        ActionTile("Page change", "⎗", false, Modifier.weight(1f)) { popup = "page" }
                        ActionTile("Volume keys", "±", settings.flag("vol", true), Modifier.weight(1f)) { settings.putFlag("vol", !settings.flag("vol", true)) }
                        ActionTile("Word wrap", "‐", settings.flag("hyphen", true), Modifier.weight(1f)) { settings.putFlag("hyphen", !settings.flag("hyphen", true)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalDividerLine() {
    val t = LocalMirrorTheme.current
    Box(Modifier.fillMaxWidth().height(1.dp).background(t.onSurface.copy(alpha = 0.2f)))
}

/** The bottom tab row: Contents, Settings, Search, More. */
@Composable
fun ReaderTabBar(settingsOpen: Boolean, canSearch: Boolean, onContents: () -> Unit, onSettings: () -> Unit, onSearch: () -> Unit, onMore: () -> Unit) {
    val t = LocalMirrorTheme.current
    Row(Modifier.fillMaxWidth().background(Color(0xFF050505)).padding(top = 6.dp, bottom = 4.dp)) {
        @Composable
        fun Tab(glyph: String, label: String, on: Boolean, enabled: Boolean = true, click: () -> Unit) {
            Column(
                Modifier.weight(1f).then(if (enabled) Modifier.clickable(onClick = click) else Modifier).padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val c = if (!enabled) t.onSurface.copy(alpha = 0.3f) else if (on) t.onSurface else t.onSurface.copy(alpha = 0.65f)
                Text(glyph, color = c, fontSize = 20.sp)
                Text(label, color = c, style = MaterialTheme.typography.labelMedium)
            }
        }
        Tab("☰", "Contents", false, true, onContents)
        Tab("⚙", "Settings", settingsOpen, true, onSettings)
        Tab("⌕", "Search", false, canSearch, onSearch)
        Tab("⋯", "More", false, true, onMore)
    }
}

@Composable
fun RoundChromeButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(Color(0xCC1A1A1A)).border(1.dp, Color(0x33FFFFFF), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
