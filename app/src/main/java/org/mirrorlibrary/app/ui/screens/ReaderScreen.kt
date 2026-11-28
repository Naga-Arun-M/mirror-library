package org.mirrorlibrary.app.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.text.Html
import android.util.LruCache
import android.view.ActionMode
import android.view.GestureDetector
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.webkit.MimeTypeMap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.*

private class Loaded<T>(val value: T?)

private class PageSource(val pageCount: Int, val key: String, val render: (Int, Int) -> android.graphics.Bitmap?, val close: () -> Unit)

/** MainActivity forwards the volume keys here while a book is open. Return true if handled. */
object ReaderKeys {
    var onVolume: ((Boolean) -> Boolean)? = null
}

@Composable
fun ReaderScreen(vm: LibraryViewModel, bookId: Long, onBack: () -> Unit) {
    val t = org.mirrorlibrary.app.ui.theme.LocalMirrorTheme.current
    val context = LocalContext.current
    val palette = readerPalette(vm.settings.readerBg, t)
    val loaded by produceState<BookEntity?>(null, bookId) { value = vm.book(bookId).first() }
    val book = loaded
    if (book == null) {
        Box(Modifier.fillMaxSize().background(palette.bg))
        return
    }
    val store = remember { ReadingStore(context) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(book.id) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(15_000)
                store.addSeconds(book.id, 15)
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            val a = context.findActivity()
            if (a != null) {
                val lp = a.window.attributes
                lp.screenBrightness = -1f
                a.window.attributes = lp
            }
        }
    }
    if (book.format == "pdf" || book.format == "cbz") PdfScreen(vm, book, palette, store, onBack)
    else ReflowScreen(vm, book, palette, store, onBack)
}

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@Composable
private fun sliderColors(p: ReaderPalette) = SliderDefaults.colors(
    thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.fg.copy(alpha = 0.2f),
)

@Composable
private fun statusText(): String {
    val ctx = LocalContext.current
    val s by produceState("") {
        while (true) {
            val cal = Calendar.getInstance()
            val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val lvl = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            value = "%02d:%02d · %d%%".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), lvl)
            delay(30_000)
        }
    }
    return s
}

private fun tapZone(x: Float, width: Float, inverted: Boolean): Int {
    val f = if (width <= 0f) 0.5f else x / width
    val z = when {
        f < 0.33f -> -1
        f > 0.67f -> 1
        else -> 0
    }
    return if (inverted) -z else z
}

// ================================================================ reflowable (EPUB and text)

private sealed class Nav {
    object First : Nav()
    object Last : Nav()
    class Fraction(val f: Float) : Nav()
    class Offset(val off: Int) : Nav()
    class Anchor(val id: String) : Nav()
}

private const val READER_JS = """
(function(){
 var d=document.scrollingElement||document.documentElement;
 var M=window.__ml={};
 function W(){return document.documentElement.clientWidth||window.innerWidth;}
 function nodes(){var w=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,null);var a=[],n;while(n=w.nextNode())a.push(n);return a;}
 M.pages=function(){return Math.max(1,Math.round(d.scrollWidth/W()));};
 var busy=0;
 M.go=function(p,a){
  var x=p*W(),h=document.documentElement,cur=d.scrollLeft;
  if(!a||a==='none'||Math.abs(x-cur)<2||Math.abs(x-cur)>W()*1.5){h.style.transition='none';h.style.transform='none';h.style.opacity='1';d.scrollLeft=x;return;}
  var dir=x>cur?1:-1;
  if(a==='slide'){
   h.style.transition='none';d.scrollLeft=x;
   h.style.transform='translateX('+(dir*W()*0.35)+'px)';h.style.opacity='0.2';
   void h.offsetWidth;
   h.style.transition='transform 230ms cubic-bezier(.2,.8,.2,1),opacity 230ms ease-out';
   h.style.transform='translateX(0)';h.style.opacity='1';
  } else if(a==='fade'){
   h.style.transition='none';d.scrollLeft=x;h.style.opacity='0';void h.offsetWidth;
   h.style.transition='opacity 220ms ease-out';h.style.opacity='1';
  } else {
   h.style.transition='none';d.scrollLeft=x;
   h.style.transformOrigin=(dir>0?'left':'right')+' center';
   h.style.transform='perspective(1500px) rotateY('+(dir>0?-75:75)+'deg)';h.style.opacity='0.3';
   void h.offsetWidth;
   h.style.transition='transform 340ms cubic-bezier(.2,.7,.2,1),opacity 340ms ease-out';
   h.style.transform='perspective(1500px) rotateY(0deg)';h.style.opacity='1';
  }
 };
 M.sel=function(){var s=window.getSelection();if(!s||s.rangeCount===0||s.isCollapsed)return null;var r=s.getRangeAt(0);var pre=document.createRange();pre.selectNodeContents(document.body);pre.setEnd(r.startContainer,r.startOffset);var st=pre.toString().length;var t=r.toString();return JSON.stringify({s:st,e:st+t.length,t:t});};
 M.clear=function(){var s=window.getSelection();if(s)s.removeAllRanges();};
 M.mark=function(st,en,id){var ns=nodes(),pos=0;for(var i=0;i<ns.length;i++){var n=ns[i],len=n.nodeValue.length,a=Math.max(st,pos),b=Math.min(en,pos+len);if(a<b){try{var r=document.createRange();r.setStart(n,a-pos);r.setEnd(n,b-pos);var m=document.createElement('mark');m.className='mlhl';m.setAttribute('data-id',id);r.surroundContents(m);}catch(e){}}pos+=len;}};
 M.markAll=function(l){for(var i=0;i<l.length;i++)M.mark(l[i][0],l[i][1],l[i][2]);};
 M.unmark=function(id){var ms=document.querySelectorAll('mark[data-id="'+id+'"]');for(var i=0;i<ms.length;i++){var m=ms[i],p=m.parentNode;while(m.firstChild)p.insertBefore(m.firstChild,m);p.removeChild(m);p.normalize();}};
 M.pageOf=function(off){var ns=nodes(),pos=0;for(var i=0;i<ns.length;i++){var n=ns[i],len=n.nodeValue.length;if(off<=pos+len&&len>0){var o=Math.max(0,Math.min(len-1,off-pos));var r=document.createRange();r.setStart(n,o);r.setEnd(n,o+1);var rc=r.getClientRects();if(rc.length)return Math.max(0,Math.floor((rc[0].left+d.scrollLeft)/W()));return 0;}pos+=len;}return 0;};
 M.pageOfId=function(id){var el=document.getElementById(id);if(!el)el=document.getElementsByName(id)[0];if(!el)return 0;var rc=el.getBoundingClientRect();return Math.max(0,Math.floor((rc.left+d.scrollLeft)/W()));};
})();
"""

private fun reflowCss(p: ReaderPalette, s: org.mirrorlibrary.app.data.AppSettings): String {
    val family = when (s.readerFont) {
        "sans" -> "'Roboto','Noto Sans',sans-serif"
        "mono" -> "'Roboto Mono','Droid Sans Mono',monospace"
        else -> if (s.readerFont.startsWith("f:")) "'MLCustom',Georgia,serif" else "Georgia,'Noto Serif',serif"
    }
    val face = if (s.readerFont.startsWith("f:"))
        "@font-face{font-family:'MLCustom';src:url('https://epub.local/__font/" + Uri.encode(s.readerFont.removePrefix("f:")) + "');}" else ""
    val m = s.readerMargin + 6
    val top = 22
    val bottom = 14
    val weight = if (s.flag("bold", false)) 600 else 400
    val align = if (s.flag("justify", true)) "justify" else "left"
    val hyph = if (s.flag("hyphen", true)) "auto" else "manual"
    return face + "html{height:@Hpx !important;width:@Wpx !important;overflow:hidden !important;margin:0 !important;padding:0 !important;" +
        "background:${p.bg.css()} !important;color:${p.fg.css()} !important;}" +
        "body{height:calc(@Hpx - ${top + bottom}px) !important;margin:${top}px 0 ${bottom}px 0 !important;padding:0 ${m}px !important;" +
        "box-sizing:content-box !important;width:calc(@Wpx - ${2 * m}px) !important;max-width:none !important;" +
        "column-width:calc(@Wpx - ${2 * m}px) !important;column-gap:${2 * m}px !important;column-fill:auto !important;" +
        "overflow:visible !important;font-family:$family !important;font-size:${s.readerSize}px !important;" +
        "line-height:${s.readerLine} !important;font-weight:$weight !important;text-align:$align !important;" +
        "hyphens:$hyph !important;-webkit-hyphens:$hyph !important;overflow-wrap:break-word;}" +
        "body{display:block !important;position:static !important;float:none !important;}" +
        "body *{color:inherit !important;background-color:transparent !important;font-family:inherit !important;max-width:100% !important;}" +
        "h1,h2,h3,h4{break-after:avoid;text-align:left !important;}" +
        "a,a *{color:${p.accent.css()} !important;}" +
        "img,svg,video{max-width:100% !important;max-height:calc(@Hpx - ${top + bottom + 8}px) !important;height:auto !important;" +
        "width:auto;object-fit:contain;break-inside:avoid;}" +
        "mark.mlhl{background-color:rgba(255,200,0,0.38) !important;color:inherit !important;}"
}

private fun blocked(code: Int) =
    WebResourceResponse("text/plain", "utf-8", code, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))

private fun mimeFor(ext: String): String = when (ext) {
    "css" -> "text/css"
    "svg" -> "image/svg+xml"
    "ncx" -> "application/x-dtbncx+xml"
    else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
}

/** WebView with our own selection menu: Highlight, Copy, Look up, Search web. */
private class ReaderWebView(ctx: Context) : WebView(ctx) {
    var selecting = false
    var onAction: (String) -> Unit = {}

    override fun startActionMode(callback: ActionMode.Callback?, type: Int): ActionMode? {
        if (callback == null) return super.startActionMode(callback, type)
        val wrapped = object : ActionMode.Callback2() {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                selecting = true
                menu.clear()
                menu.add(0, 9001, 0, "Highlight")
                menu.add(0, 9002, 1, "Copy")
                menu.add(0, 9003, 2, "Look up")
                menu.add(0, 9004, 3, "Search web")
                return true
            }

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                val action = when (item.itemId) {
                    9001 -> "highlight"
                    9002 -> "copy"
                    9003 -> "lookup"
                    9004 -> "web"
                    else -> return false
                }
                onAction(action)
                mode.finish()
                return true
            }

            override fun onDestroyActionMode(mode: ActionMode) {
                selecting = false
            }

            override fun onGetContentRect(mode: ActionMode, view: View, outRect: android.graphics.Rect) {
                if (callback is ActionMode.Callback2) callback.onGetContentRect(mode, view, outRect)
                else super.onGetContentRect(mode, view, outRect)
            }
        }
        return super.startActionMode(wrapped, type)
    }
}

@Stable
private class ReflowState(val source: ReflowSource, startChapter: Int, startFrac: Float) {
    var chapter by mutableIntStateOf(startChapter)
    var page by mutableIntStateOf(0)
    var pages by mutableIntStateOf(1)
    var nav: Nav = Nav.Fraction(startFrac)
    var web: ReaderWebView? = null
    var loadedChapter = -1
    var loadedCss = ""
    var highlights: () -> List<Highlight> = { emptyList() }
    var onTap: (Float, Float) -> Unit = { _, _ -> }
    var onSwipe: (Int) -> Unit = {}
    var onSelection: (String, Int, Int, String) -> Unit = { _, _, _, _ -> }

    val n: Int get() = source.spine.size
    fun fraction(): Float = page / pages.toFloat()
    fun loc(): String = "e:$chapter:${(fraction() * 100).toInt()}"
    fun progress(): Float = (chapter + fraction()) / n

    var anim = "slide"

    private fun go(p: Int, animate: Boolean = false) {
        val q = p.coerceIn(0, pages - 1)
        page = q
        web?.evaluateJavascript("window.__ml&&__ml.go($q,'${if (animate) anim else "none"}')", null)
    }

    fun turn(d: Int) {
        val p = page + d
        if (p in 0 until pages) go(p, true)
        else if (d > 0 && chapter < n - 1) open(chapter + 1, Nav.First)
        else if (d < 0 && chapter > 0) open(chapter - 1, Nav.Last)
    }

    fun open(ch: Int, to: Nav) {
        val c = ch.coerceIn(0, n - 1)
        nav = to
        if (c == chapter && loadedChapter == c) {
            applyNav()
        } else {
            chapter = c
            page = 0
            pages = 1
        }
    }

    fun goto(loc: String) {
        val p = loc.split(":")
        val ch = p.getOrNull(1)?.toIntOrNull() ?: return
        val v = p.getOrNull(2)?.toIntOrNull() ?: 0
        when (p[0]) {
            "e" -> open(ch, Nav.Fraction(v / 100f))
            "o" -> open(ch, Nav.Offset(v))
        }
    }

    fun jumpToProgress(p: Float) {
        val x = p.coerceIn(0f, 0.9999f) * n
        val ch = x.toInt().coerceAtMost(n - 1)
        open(ch, Nav.Fraction(x - ch))
    }

    fun applyNav() {
        val w = web ?: return
        w.evaluateJavascript("window.__ml?__ml.pages():1") { r ->
            pages = r?.trim('"')?.toIntOrNull() ?: 1
            when (val t = nav) {
                is Nav.First -> go(0)
                is Nav.Last -> go(pages - 1)
                is Nav.Fraction -> go((t.f * pages).toInt())
                is Nav.Offset -> w.evaluateJavascript("__ml.pageOf(${t.off})") { q -> go(q?.toIntOrNull() ?: 0) }
                is Nav.Anchor -> w.evaluateJavascript("__ml.pageOfId(${JSONObject.quote(t.id)})") { q -> go(q?.toIntOrNull() ?: 0) }
            }
        }
    }

    fun onLoaded(view: WebView) {
        loadedChapter = chapter
        view.evaluateJavascript(READER_JS, null)
        val hs = highlights().filter { it.chapter == chapter }
        if (hs.isNotEmpty()) {
            view.evaluateJavascript("__ml.markAll([" + hs.joinToString(",") { "[${it.start},${it.end},${it.id}]" } + "])", null)
        }
        applyNav()
        val ch = chapter
        view.postDelayed({ relayout(ch) }, 500)
        view.postDelayed({ relayout(ch) }, 1600)
    }

    private fun relayout(ch: Int) {
        val w = web ?: return
        if (ch != chapter || loadedChapter != ch) return
        val f = fraction()
        w.evaluateJavascript("window.__ml?__ml.pages():1") { r ->
            val np = r?.trim('"')?.toIntOrNull() ?: 1
            if (np != pages && ch == chapter) {
                pages = np
                go((f * np).toInt())
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun ReflowWebView(st: ReflowState, cssTemplate: String, bg: Int) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val css = cssTemplate.replace("@W", maxWidth.value.toInt().toString()).replace("@H", maxHeight.value.toInt().toString())
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val wv = ReaderWebView(ctx)
            st.web = wv
            wv.settings.javaScriptEnabled = true
            wv.settings.allowFileAccess = false
            wv.settings.allowContentAccess = false
            wv.settings.blockNetworkLoads = true
            wv.settings.setSupportZoom(false)
            wv.settings.builtInZoomControls = false
            wv.settings.textZoom = 100
            wv.isVerticalScrollBarEnabled = false
            wv.isHorizontalScrollBarEnabled = false
            wv.overScrollMode = View.OVER_SCROLL_NEVER

            wv.onAction = { action ->
                wv.evaluateJavascript("__ml.sel()") { raw ->
                    try {
                        val inner = JSONTokener(raw ?: "null").nextValue() as? String
                        if (inner != null) {
                            val o = JSONObject(inner)
                            st.onSelection(action, o.getInt("s"), o.getInt("e"), o.getString("t"))
                        }
                    } catch (e: Exception) {
                    }
                }
            }

            val activity = ctx.findActivity()
            val gd = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    if (!wv.selecting) st.onTap(e.x, wv.width.toFloat())
                    return false
                }

                override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                    if (e1 == null || wv.selecting) return false
                    val dx = e2.x - e1.x
                    val dy = e2.y - e1.y
                    if (abs(dx) > abs(dy) * 1.5f && abs(dx) > 120f && abs(vx) > 600f) {
                        st.onSwipe(if (dx < 0) 1 else -1)
                        return true
                    }
                    return false
                }

                override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                    if (e1 == null || wv.selecting || activity == null) return false
                    if (e1.x < wv.width * 0.12f && abs(dy) > abs(dx)) {
                        val lp = activity.window.attributes
                        val cur = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                        lp.screenBrightness = (cur + dy / wv.height).coerceIn(0.02f, 1f)
                        activity.window.attributes = lp
                        return true
                    }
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
                    if (path.startsWith("__font/")) {
                        val ff = File(FontStore.dir(view.context), path.removePrefix("__font/").replace("/", ""))
                        return if (ff.exists()) WebResourceResponse("application/octet-stream", null, 200, "OK", emptyMap(), ff.inputStream()) else blocked(404)
                    }
                    val bytes = st.source.open(path) ?: return blocked(404)
                    val ext = path.substringAfterLast('.', "").lowercase()
                    return try {
                        if (ext == "xhtml" || ext == "html" || ext == "htm" || ext == "xml") {
                            val html = bytes.toString(Charsets.UTF_8)
                            val inject = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><style>${st.loadedCss}</style>"
                            val i = html.indexOf("</head>", ignoreCase = true)
                            val out = if (i >= 0) html.substring(0, i) + inject + html.substring(i) else inject + html
                            WebResourceResponse(
                                "text/html", "utf-8", 200, "OK",
                                mapOf("Content-Security-Policy" to "script-src 'none'; object-src 'none'"),
                                ByteArrayInputStream(out.toByteArray()),
                            )
                        } else {
                            WebResourceResponse(mimeFor(ext), null, 200, "OK", emptyMap(), ByteArrayInputStream(bytes))
                        }
                    } catch (e: Exception) {
                        blocked(500)
                    }
                }

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url
                    if (url.host == "epub.local") {
                        val idx = st.source.spine.indexOf((url.path ?: "").trimStart('/'))
                        if (idx >= 0) {
                            val frag = url.fragment
                            st.open(idx, if (frag != null) Nav.Anchor(frag) else Nav.First)
                        }
                    }
                    return true
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    st.onLoaded(view)
                }
            }
            wv
        },
        update = { wv ->
            wv.setBackgroundColor(bg)
            val ch = st.chapter
            val key = "$ch|$css"
            if (wv.tag != key) {
                if (st.loadedChapter == ch && st.loadedCss != css) st.nav = Nav.Fraction(st.fraction())
                st.loadedCss = css
                wv.tag = key
                wv.loadUrl("https://epub.local/" + Uri.encode(st.source.spine[ch], "/"))
            }
        },
        onRelease = { it.destroy() },
    )
    }
}

private fun plainText(html: String): String {
    val noBlocks = html.replace(Regex("(?is)<(script|style|head)[^>]*>.*?</\\1>"), " ")
    val noTags = noBlocks.replace(Regex("<[^>]+>"), " ")
    return Html.fromHtml(noTags, Html.FROM_HTML_MODE_LEGACY).toString().replace(Regex("\\s+"), " ")
}

private fun searchBook(src: ReflowSource, q: String): List<TocItem> {
    val out = mutableListOf<TocItem>()
    val needle = q.lowercase()
    for (i in src.spine.indices) {
        val bytes = src.open(src.spine[i]) ?: continue
        val text = plainText(bytes.toString(Charsets.UTF_8))
        val low = text.lowercase()
        var from = 0
        while (out.size < 300) {
            val k = low.indexOf(needle, from)
            if (k < 0) break
            val a = maxOf(0, k - 30)
            val b = minOf(text.length, k + needle.length + 50)
            val pct = (k * 100 / maxOf(1, text.length)).coerceAtMost(99)
            out.add(TocItem("${src.titleFor(i)}: …${text.substring(a, b).trim()}…", "e:$i:$pct"))
            from = k + needle.length
        }
        if (out.size >= 300) break
    }
    return out
}

@Composable
private fun ReaderFooter(palette: ReaderPalette, left: String, right: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(left, color = palette.dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(right, color = palette.dim, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun ReflowScreen(vm: LibraryViewModel, book: BookEntity, palette: ReaderPalette, store: ReadingStore, onBack: () -> Unit) {
    val settings = vm.settings
    val context = LocalContext.current
    val opened by produceState<Loaded<ReflowSource>?>(null, book.id) {
        value = Loaded(
            withContext(Dispatchers.IO) {
                try {
                    if (book.format == "epub") EpubBook.open(File(book.filePath)) else TextBook.fromFile(File(book.filePath), book.format)
                } catch (e: Exception) {
                    null
                }
            }
        )
    }
    val openedNow = opened
    DisposableEffect(openedNow) { onDispose { openedNow?.value?.close() } }
    if (openedNow == null) {
        Box(Modifier.fillMaxSize().background(palette.bg))
        return
    }
    val source = openedNow.value
    if (source == null) {
        ReaderMessage("This book could not be opened.", palette, onBack)
        return
    }
    val n = source.spine.size
    val start = remember {
        val parts = (store.position(book.id) ?: "").split(":")
        if (parts.size >= 3 && parts[0] == "e") {
            Pair((parts[1].toIntOrNull() ?: 0).coerceIn(0, n - 1), (parts[2].toIntOrNull() ?: 0) / 100f)
        } else Pair(0, 0f)
    }
    val st = remember(source) { ReflowState(source, start.first, start.second) }
    val highlights = remember(book.id) { mutableStateListOf<Highlight>().apply { addAll(store.highlights(book.id)) } }
    val css = reflowCss(palette, settings)
    val status = statusText()

    st.highlights = { highlights.toList() }
    val inverted = settings.opt("tap", "normal") == "inverted"
    val swipeOn = settings.flag("swipe", true)
    var chromeToggle by remember { mutableStateOf({}) }
    st.onTap = { x, w ->
        when (val z = tapZone(x, w, inverted)) {
            0 -> chromeToggle()
            else -> st.turn(z)
        }
    }
    st.onSwipe = { d -> if (swipeOn) st.turn(d) }
    st.anim = settings.opt("anim", "slide")
    var lookupWord by remember { mutableStateOf<String?>(null) }
    val lookupText = lookupWord
    if (lookupText != null) {
        val results = remember(lookupText) { Dictionaries.lookup(context, lookupText) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { lookupWord = null },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { lookupWord = null }) { Text("Close") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    lookupWord = null
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://en.wiktionary.org/wiki/" + Uri.encode(lookupText.lowercase())))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (ex: Exception) {
                    }
                }) { Text("Wiktionary") }
            },
            title = { Text(lookupText) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (results.isEmpty()) Text("Not found in your dictionaries.")
                    results.forEach { (name, def) ->
                        Text(name, style = MaterialTheme.typography.labelMedium)
                        Text(def, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                    }
                }
            },
        )
    }
    st.onSelection = { action, s, e, text ->
        when (action) {
            "highlight" -> {
                val h = Highlight(System.currentTimeMillis(), st.chapter, s, e, text.trim(), "")
                highlights.add(h)
                store.saveHighlights(book.id, highlights.toList())
                st.web?.evaluateJavascript("__ml.mark(${h.start},${h.end},${h.id});__ml.clear()", null)
            }
            "copy" -> {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("text", text))
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                st.web?.evaluateJavascript("__ml.clear()", null)
            }
            "lookup" -> {
                lookupWord = text.trim().take(60).trim { !it.isLetterOrDigit() }.ifEmpty { text.trim().take(60) }
                st.web?.evaluateJavascript("__ml.clear()", null)
            }
            "web" -> {
                val word = text.trim().take(80)
                val uri = if (action == "lookup") "https://en.wiktionary.org/wiki/" + Uri.encode(word.lowercase())
                else "https://duckduckgo.com/?q=" + Uri.encode(word)
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (ex: Exception) {
                    Toast.makeText(context, "No browser found", Toast.LENGTH_SHORT).show()
                }
                st.web?.evaluateJavascript("__ml.clear()", null)
            }
        }
    }

    DisposableEffect(settings) {
        ReaderKeys.onVolume = { up ->
            if (settings.flag("vol", true)) {
                st.turn(if (up) -1 else 1)
                true
            } else false
        }
        onDispose { ReaderKeys.onVolume = null }
    }

    SaveProgress(vm, book, store) { Pair(st.progress(), st.loc()) }

    ReaderFrame(
        book = book, palette = palette, settings = settings, store = store,
        loc = { st.loc() },
        label = { "${source.titleFor(st.chapter)} · p. ${st.page + 1}" },
        contents = source.toc.map { TocItem(it.title, "e:${it.spineIndex}:0") },
        onGoto = { l -> st.goto(l) },
        onBack = onBack,
        onSearch = { q -> searchBook(source, q) },
        progress = { st.progress() },
        onSeek = { f -> st.jumpToProgress(f) },
        onTurn = { d -> st.turn(d) },
        highlights = highlights,
        onHighlightEdit = { h, note ->
            if (note == null) {
                highlights.remove(h)
                if (h.chapter == st.chapter) st.web?.evaluateJavascript("__ml.unmark(${h.id})", null)
            } else {
                val i = highlights.indexOfFirst { it.id == h.id }
                if (i >= 0) highlights[i] = h.copy(note = note)
            }
            store.saveHighlights(book.id, highlights.toList())
        },
        bottom = {
            var sl by remember(st.chapter, st.page) { mutableFloatStateOf(st.progress()) }
            Text(
                "${source.titleFor(st.chapter)}  ·  page ${st.page + 1} of ${st.pages}",
                color = palette.dim, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "‹", color = palette.fg, style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.clickable { st.open(st.chapter - 1, Nav.First) }.padding(horizontal = 12.dp),
                )
                Slider(
                    value = sl, onValueChange = { sl = it },
                    onValueChangeFinished = { st.jumpToProgress(sl) },
                    valueRange = 0f..1f, colors = sliderColors(palette), modifier = Modifier.weight(1f),
                )
                Text(
                    "›", color = palette.fg, style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.clickable { st.open(st.chapter + 1, Nav.First) }.padding(horizontal = 12.dp),
                )
            }
        },
    ) { toggleChrome ->
        chromeToggle = toggleChrome
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                ReflowWebView(st, css, palette.bg.toArgb())
            }
            if (settings.flag("footer", true)) {
                ReaderFooter(
                    palette,
                    left = source.titleFor(st.chapter),
                    right = "${st.page + 1}/${st.pages} · ${(st.progress() * 100).toInt()}% · $status",
                )
            }
        }
    }
}

// ================================================================ PDF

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
private fun PdfPageView(docKey: String, render: (Int, Int) -> android.graphics.Bitmap?, index: Int, widthPx: Int, invert: Boolean, onZoom: (Boolean) -> Unit) {
    val key = "$docKey:$index:$widthPx"
    val bmp by produceState<ImageBitmap?>(PageCache.cache.get(key), key) {
        if (value == null) {
            val r = withContext(Dispatchers.IO) {
                try {
                    render(index, widthPx)?.asImageBitmap()
                } catch (e: Exception) {
                    null
                }
            }
            if (r != null) PageCache.cache.put(key, r)
            value = r
        }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(scale) { onZoom(scale > 1.01f) }
    val img = bmp
    Box(
        Modifier.fillMaxSize().clipToBounds().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                    val event = awaitPointerEvent()
                    if (event.changes.size > 1 || scale > 1.01f) {
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        if (scale <= 1.01f) {
                            off = Offset.Zero
                        } else {
                            val mx = size.width * (scale - 1f) / 2f
                            val my = size.height * (scale - 1f) / 2f
                            off = Offset((off.x + pan.x).coerceIn(-mx, mx), (off.y + pan.y).coerceIn(-my, my))
                        }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        if (img != null) {
            Image(
                img, contentDescription = "Page ${index + 1}", contentScale = ContentScale.Fit,
                colorFilter = if (invert) invertFilter else null,
                modifier = Modifier.fillMaxSize().graphicsLayer(
                    scaleX = scale, scaleY = scale, translationX = off.x, translationY = off.y,
                ),
            )
        }
    }
}

@Composable
private fun PdfScreen(vm: LibraryViewModel, book: BookEntity, palette: ReaderPalette, store: ReadingStore, onBack: () -> Unit) {
    val settings = vm.settings
    val opened by produceState<Loaded<PageSource>?>(null, book.id) {
        value = Loaded(withContext(Dispatchers.IO) {
            if (book.format == "cbz") CbzBook.open(File(book.filePath))?.let { c ->
                PageSource(c.pageCount, book.filePath, { i, w -> c.decode(i, w) }, { c.close() })
            } else PdfDoc.open(File(book.filePath))?.let { d ->
                PageSource(d.pageCount, d.key, { i, w -> d.render(i, w) }, { d.close() })
            }
        })
    }
    val openedNow = opened
    DisposableEffect(openedNow) { onDispose { openedNow?.value?.close?.invoke() } }
    if (openedNow == null) {
        Box(Modifier.fillMaxSize().background(palette.bg))
        return
    }
    val doc = openedNow.value
    if (doc == null || doc.pageCount == 0) {
        ReaderMessage("This file could not be opened.", palette, onBack)
        return
    }
    val count = doc.pageCount
    val startPage = remember {
        val parts = (store.position(book.id) ?: "").split(":")
        if (parts.size >= 2 && parts[0] == "p") (parts[1].toIntOrNull() ?: 0).coerceIn(0, count - 1) else 0
    }
    val pager = rememberPagerState(initialPage = startPage) { count }
    val scope = rememberCoroutineScope()
    var zoomed by remember { mutableStateOf(false) }
    val density = LocalDensity.current.density
    val widthPx = minOf(1500, (LocalConfiguration.current.screenWidthDp * density * 1.3f).toInt())
    val inverted = settings.opt("tap", "normal") == "inverted"
    val swipeOn = settings.flag("swipe", true)
    val rtl = book.format == "cbz" && settings.flag("rtl", false)

    fun turn(d: Int) {
        val p = (pager.currentPage + d).coerceIn(0, count - 1)
        scope.launch { pager.scrollToPage(p) }
    }

    DisposableEffect(settings) {
        ReaderKeys.onVolume = { up ->
            if (settings.flag("vol", true)) {
                turn(if (up) -1 else 1)
                true
            } else false
        }
        onDispose { ReaderKeys.onVolume = null }
    }

    SaveProgress(vm, book, store) {
        Pair(pager.currentPage.toFloat() / maxOf(1, count - 1), "p:${pager.currentPage}")
    }
    val status = statusText()

    ReaderFrame(
        book = book, palette = palette, settings = settings, store = store,
        loc = { "p:${pager.currentPage}" },
        progress = { pager.currentPage.toFloat() / maxOf(1, count - 1) },
        onSeek = { f -> scope.launch { pager.scrollToPage((f * (count - 1)).roundToInt().coerceIn(0, count - 1)) } },
        onTurn = { d -> turn(d) },
        label = { "Page ${pager.currentPage + 1}" },
        contents = emptyList(),
        onGoto = { l ->
            val p = l.split(":")
            val i = p.getOrNull(1)?.toIntOrNull()
            if (p[0] == "p" && i != null) scope.launch { pager.scrollToPage(i.coerceIn(0, count - 1)) }
        },
        onBack = onBack,
        bottom = {
            Text("Page ${pager.currentPage + 1} of $count", color = palette.dim, style = MaterialTheme.typography.bodySmall)
            if (count > 1) {
                Slider(
                    value = pager.currentPage.toFloat(),
                    onValueChange = { v -> scope.launch { pager.scrollToPage(v.roundToInt().coerceIn(0, count - 1)) } },
                    valueRange = 0f..(count - 1).toFloat(), colors = sliderColors(palette),
                )
            }
        },
    ) { toggleChrome ->
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier.weight(1f).fillMaxWidth().pointerInput(inverted) {
                    detectTapGestures(onTap = { o ->
                        when (val z = tapZone(o.x, size.width.toFloat(), inverted)) {
                            0 -> toggleChrome()
                            else -> turn(z)
                        }
                    })
                },
            ) {
                HorizontalPager(state = pager, userScrollEnabled = swipeOn && !zoomed, beyondViewportPageCount = 1) { i ->
                    PdfPageView(doc.key, doc.render, if (rtl) count - 1 - i else i, widthPx, invert = !palette.light && book.format != "cbz") { zoomed = it }
                }
            }
            if (settings.flag("footer", true)) {
                ReaderFooter(
                    palette, left = book.title,
                    right = "${pager.currentPage + 1}/$count · ${(pager.currentPage * 100 / maxOf(1, count - 1))}% · $status",
                )
            }
        }
    }
}
