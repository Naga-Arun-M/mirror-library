package org.mirrorlibrary.app.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.text.Html
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.webkit.MimeTypeMap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.ByteArrayInputStream
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.*
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

private class Loaded<T>(val value: T?)

@Composable
fun ReaderScreen(vm: LibraryViewModel, bookId: Long, onBack: () -> Unit) {
    val t = LocalMirrorTheme.current
    val context = LocalContext.current
    val settings = vm.settings
    val palette = readerPalette(settings.readerBg, t)
    val loaded by produceState<BookEntity?>(null, bookId) { value = vm.book(bookId).first() }
    val book = loaded
    if (book == null) {
        Box(Modifier.fillMaxSize().background(palette.bg))
        return
    }
    val store = remember { ReadingStore(context) }
    when (book.format) {
        "epub" -> EpubScreen(vm, book, palette, store, onBack)
        "pdf" -> PdfScreen(vm, book, palette, store, onBack)
        else -> TextScreen(vm, book, palette, store, onBack)
    }
}

@Composable
private fun sliderColors(p: ReaderPalette) = SliderDefaults.colors(
    thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.fg.copy(alpha = 0.2f),
)

// ---------------------------------------------------------------- EPUB

private fun readerCss(p: ReaderPalette, s: org.mirrorlibrary.app.data.AppSettings): String {
    val family = when (s.readerFont) {
        "sans" -> "'Roboto','Noto Sans',sans-serif"
        "mono" -> "'Roboto Mono','Droid Sans Mono',monospace"
        else -> "Georgia,'Noto Serif',serif"
    }
    return "html,body{background:${p.bg.css()} !important;color:${p.fg.css()} !important;}" +
        "body{font-family:$family !important;font-size:${s.readerSize}px !important;line-height:${s.readerLine} !important;" +
        "padding:28px ${s.readerMargin}px 96px ${s.readerMargin}px !important;margin:0 !important;overflow-wrap:break-word;}" +
        "body *{color:inherit !important;background-color:transparent !important;font-family:inherit !important;}" +
        "a,a *{color:${p.accent.css()} !important;}" +
        "img,svg,video{max-width:100% !important;height:auto !important;}"
}

private class WebHolder {
    var css = ""
    var restore = 0f
    var chapter = 0
    var onScroll: (Float) -> Unit = {}
    var onTap: () -> Unit = {}
    var onLink: (Int) -> Unit = {}
}

private fun blocked(code: Int) =
    WebResourceResponse("text/plain", "utf-8", code, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))

private fun mimeFor(ext: String): String = when (ext) {
    "css" -> "text/css"
    "svg" -> "image/svg+xml"
    "ncx" -> "application/x-dtbncx+xml"
    else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun EpubWebView(
    book: EpubBook,
    chapter: Int,
    restore: () -> Float,
    css: String,
    bg: Int,
    onScroll: (Float) -> Unit,
    onTap: () -> Unit,
    onLink: (Int) -> Unit,
) {
    val holder = remember { WebHolder() }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val wv = WebView(ctx)
            val density = ctx.resources.displayMetrics.density
            wv.settings.javaScriptEnabled = false
            wv.settings.allowFileAccess = false
            wv.settings.allowContentAccess = false
            wv.settings.blockNetworkLoads = true
            wv.settings.setSupportZoom(false)
            wv.settings.builtInZoomControls = false
            wv.settings.textZoom = 100
            wv.isVerticalScrollBarEnabled = false
            wv.overScrollMode = View.OVER_SCROLL_NEVER
            wv.setOnScrollChangeListener { v, _, y, _, _ ->
                val w = v as WebView
                val range = w.contentHeight * density - w.height
                if (range > 0) holder.onScroll((y / range).coerceIn(0f, 1f))
            }
            val gd = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    holder.onTap()
                    return false
                }
            })
            wv.setOnTouchListener { _, ev ->
                gd.onTouchEvent(ev)
                false
            }
            wv.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    val url = request.url
                    if (url.host != "epub.local") return blocked(403)
                    val path = (url.path ?: "").trimStart('/')
                    val entry = book.zip.getEntry(path) ?: return blocked(404)
                    val ext = path.substringAfterLast('.', "").lowercase()
                    return try {
                        if (ext == "xhtml" || ext == "html" || ext == "htm" || ext == "xml") {
                            val html = book.zip.getInputStream(entry).use { it.readBytes() }.toString(Charsets.UTF_8)
                            val inject = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><style>${holder.css}</style>"
                            val i = html.indexOf("</head>", ignoreCase = true)
                            val out = if (i >= 0) html.substring(0, i) + inject + html.substring(i) else inject + html
                            WebResourceResponse("text/html", "utf-8", ByteArrayInputStream(out.toByteArray()))
                        } else {
                            WebResourceResponse(mimeFor(ext), null, book.zip.getInputStream(entry))
                        }
                    } catch (e: Exception) {
                        blocked(500)
                    }
                }

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url
                    if (url.host == "epub.local") {
                        val idx = book.spine.indexOf((url.path ?: "").trimStart('/'))
                        if (idx == holder.chapter && url.fragment != null) return false
                        if (idx >= 0) holder.onLink(idx)
                    }
                    return true
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    val f = holder.restore
                    if (f > 0f) {
                        view.postDelayed({
                            val range = (view.contentHeight * density - view.height).toInt()
                            if (range > 0) view.scrollTo(0, (f * range).toInt())
                        }, 150)
                    }
                }
            }
            wv
        },
        update = { wv ->
            holder.onScroll = onScroll
            holder.onTap = onTap
            holder.onLink = onLink
            wv.setBackgroundColor(bg)
            val key = "$chapter|$css"
            if (wv.tag != key) {
                wv.tag = key
                holder.css = css
                holder.chapter = chapter
                holder.restore = restore()
                wv.loadUrl("https://epub.local/" + Uri.encode(book.spine[chapter], "/"))
            }
        },
        onRelease = { it.destroy() },
    )
}

@Composable
private fun EpubScreen(vm: LibraryViewModel, book: BookEntity, palette: ReaderPalette, store: ReadingStore, onBack: () -> Unit) {
    val settings = vm.settings
    val opened by produceState<Loaded<EpubBook>?>(null, book.id) {
        value = Loaded(withContext(Dispatchers.IO) { EpubBook.open(File(book.filePath)) })
    }
    val openedNow = opened
    DisposableEffect(openedNow) { onDispose { openedNow?.value?.close() } }
    val epub = openedNow?.value
    if (opened == null) {
        Box(Modifier.fillMaxSize().background(palette.bg))
        return
    }
    if (epub == null) {
        ReaderMessage("This book could not be opened.", palette, onBack)
        return
    }
    val n = epub.spine.size
    val start = remember {
        val parts = (store.position(book.id) ?: "").split(":")
        if (parts.size >= 3 && parts[0] == "e") {
            Pair((parts[1].toIntOrNull() ?: 0).coerceIn(0, n - 1), (parts[2].toIntOrNull() ?: 0) / 100f)
        } else Pair(0, 0f)
    }
    var chapter by remember { mutableIntStateOf(start.first) }
    var fraction by remember { mutableFloatStateOf(start.second) }
    val css = readerCss(palette, settings)

    fun go(i: Int, f: Float = 0f) {
        chapter = i.coerceIn(0, n - 1)
        fraction = f
    }
    fun loc() = "e:$chapter:${(fraction * 100).roundToInt()}"

    SaveProgress(vm, book, store) { Pair((chapter + fraction) / n, loc()) }

    ReaderFrame(
        book = book, palette = palette, settings = settings, store = store,
        loc = { loc() },
        label = { epub.titleFor(chapter) },
        contents = epub.toc.map { TocItem(it.title, "e:${it.spineIndex}:0") },
        onGoto = { l ->
            val p = l.split(":")
            if (p.size >= 3 && p[0] == "e") go(p[1].toIntOrNull() ?: 0, (p[2].toIntOrNull() ?: 0) / 100f)
        },
        onBack = onBack,
        bottom = {
            var sl by remember(chapter) { mutableFloatStateOf(chapter.toFloat()) }
            Text(epub.titleFor(chapter), color = palette.dim, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    "‹", color = palette.fg, style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.clickable { go(chapter - 1) }.padding(horizontal = 12.dp),
                )
                if (n > 1) {
                    Slider(
                        value = sl, onValueChange = { sl = it },
                        onValueChangeFinished = { go(sl.roundToInt()) },
                        valueRange = 0f..(n - 1).toFloat(), colors = sliderColors(palette),
                        modifier = Modifier.weight(1f),
                    )
                } else Spacer(Modifier.weight(1f))
                Text(
                    "›", color = palette.fg, style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.clickable { go(chapter + 1) }.padding(horizontal = 12.dp),
                )
            }
        },
    ) { onTap ->
        EpubWebView(
            book = epub, chapter = chapter, restore = { fraction }, css = css, bg = palette.bg.toArgb(),
            onScroll = { fraction = it }, onTap = onTap, onLink = { go(it) },
        )
    }
}

// ---------------------------------------------------------------- PDF

private object PageCache {
    val cache = LruCache<String, ImageBitmap>(6)
}

private val invertFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
)

@Composable
private fun PdfPage(doc: PdfDoc, index: Int, widthPx: Int, invert: Boolean) {
    val key = "${doc.key}:$index:$widthPx"
    val bmp by produceState<ImageBitmap?>(PageCache.cache.get(key), key) {
        if (value == null) {
            val r = withContext(Dispatchers.IO) {
                try {
                    doc.render(index, widthPx).asImageBitmap()
                } catch (e: Exception) {
                    null
                }
            }
            if (r != null) PageCache.cache.put(key, r)
            value = r
        }
    }
    val img = bmp
    if (img == null) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.707f))
    } else {
        Image(
            img, contentDescription = "Page ${index + 1}", contentScale = ContentScale.FillWidth,
            colorFilter = if (invert) invertFilter else null, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PdfScreen(vm: LibraryViewModel, book: BookEntity, palette: ReaderPalette, store: ReadingStore, onBack: () -> Unit) {
    val opened by produceState<Loaded<PdfDoc>?>(null, book.id) {
        value = Loaded(withContext(Dispatchers.IO) { PdfDoc.open(File(book.filePath)) })
    }
    val openedNow = opened
    DisposableEffect(openedNow) { onDispose { openedNow?.value?.close() } }
    val doc = openedNow?.value
    if (opened == null) {
        Box(Modifier.fillMaxSize().background(palette.bg))
        return
    }
    if (doc == null || doc.pageCount == 0) {
        ReaderMessage("This PDF could not be opened.", palette, onBack)
        return
    }
    val count = doc.pageCount
    val startPage = remember {
        val parts = (store.position(book.id) ?: "").split(":")
        if (parts.size >= 2 && parts[0] == "p") (parts[1].toIntOrNull() ?: 0).coerceIn(0, count - 1) else 0
    }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = startPage)
    val scope = rememberCoroutineScope()
    val widthPx = minOf(1100, (LocalConfiguration.current.screenWidthDp * LocalDensity.current.density).toInt())

    SaveProgress(vm, book, store) {
        Pair(state.firstVisibleItemIndex.toFloat() / maxOf(1, count - 1), "p:${state.firstVisibleItemIndex}")
    }

    ReaderFrame(
        book = book, palette = palette, settings = vm.settings, store = store,
        loc = { "p:${state.firstVisibleItemIndex}" },
        label = { "Page ${state.firstVisibleItemIndex + 1}" },
        contents = emptyList(),
        onGoto = { l ->
            val p = l.split(":")
            val i = p.getOrNull(1)?.toIntOrNull()
            if (p[0] == "p" && i != null) scope.launch { state.scrollToItem(i.coerceIn(0, count - 1)) }
        },
        onBack = onBack,
        bottom = {
            Text("Page ${state.firstVisibleItemIndex + 1} of $count", color = palette.dim, style = MaterialTheme.typography.bodySmall)
            if (count > 1) {
                Slider(
                    value = state.firstVisibleItemIndex.toFloat(),
                    onValueChange = { v -> scope.launch { state.scrollToItem(v.roundToInt().coerceIn(0, count - 1)) } },
                    valueRange = 0f..(count - 1).toFloat(), colors = sliderColors(palette),
                )
            }
        },
    ) { onTap ->
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(count) { i -> PdfPage(doc, i, widthPx, invert = !palette.light) }
        }
    }
}

// ---------------------------------------------------------------- Text and HTML

private fun loadParagraphs(book: BookEntity): List<String> {
    var raw = File(book.filePath).readText(Charsets.UTF_8)
    if (book.format == "html") raw = Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString()
    return raw.replace("\r\n", "\n").split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }
}

@Composable
private fun TextScreen(vm: LibraryViewModel, book: BookEntity, palette: ReaderPalette, store: ReadingStore, onBack: () -> Unit) {
    val settings = vm.settings
    val loaded by produceState<Loaded<List<String>>?>(null, book.id) {
        value = Loaded(withContext(Dispatchers.IO) {
            try {
                loadParagraphs(book)
            } catch (e: Exception) {
                null
            }
        })
    }
    if (loaded == null) {
        Box(Modifier.fillMaxSize().background(palette.bg))
        return
    }
    val paras = loaded?.value
    if (paras.isNullOrEmpty()) {
        ReaderMessage("This file has nothing to show.", palette, onBack)
        return
    }
    val last = paras.size - 1
    val startIdx = remember {
        val parts = (store.position(book.id) ?: "").split(":")
        if (parts.size >= 2 && parts[0] == "t") (parts[1].toIntOrNull() ?: 0).coerceIn(0, last) else 0
    }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = startIdx)
    val scope = rememberCoroutineScope()
    val family = when (settings.readerFont) {
        "sans" -> FontFamily.SansSerif
        "mono" -> FontFamily.Monospace
        else -> FontFamily.Serif
    }

    SaveProgress(vm, book, store) {
        Pair(state.firstVisibleItemIndex.toFloat() / maxOf(1, last), "t:${state.firstVisibleItemIndex}")
    }

    ReaderFrame(
        book = book, palette = palette, settings = settings, store = store,
        loc = { "t:${state.firstVisibleItemIndex}" },
        label = { paras.getOrNull(state.firstVisibleItemIndex)?.take(60) ?: "" },
        contents = emptyList(),
        onGoto = { l ->
            val p = l.split(":")
            val i = p.getOrNull(1)?.toIntOrNull()
            if (p[0] == "t" && i != null) scope.launch { state.scrollToItem(i.coerceIn(0, last)) }
        },
        onBack = onBack,
        bottom = {
            val pct = (state.firstVisibleItemIndex * 100f / maxOf(1, last)).roundToInt()
            Text("$pct%", color = palette.dim, style = MaterialTheme.typography.bodySmall)
            if (last > 0) {
                Slider(
                    value = state.firstVisibleItemIndex.toFloat(),
                    onValueChange = { v -> scope.launch { state.scrollToItem(v.roundToInt().coerceIn(0, last)) } },
                    valueRange = 0f..last.toFloat(), colors = sliderColors(palette),
                )
            }
        },
    ) { onTap ->
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) },
            contentPadding = PaddingValues(horizontal = settings.readerMargin.dp + 4.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(paras.size) { i ->
                Text(
                    paras[i], color = palette.fg, fontFamily = family,
                    fontSize = settings.readerSize.sp, lineHeight = (settings.readerSize * settings.readerLine).sp,
                )
            }
        }
    }
}
