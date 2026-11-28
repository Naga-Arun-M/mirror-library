package org.mirrorlibrary.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Html
import android.util.Xml
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile
import org.xmlpull.v1.XmlPullParser

/** Reads what a book file already says about itself. Fully offline. */
object MetadataExtractor {
    class Meta(
        val title: String,
        val author: String = "",
        val description: String = "",
        val categories: List<String> = emptyList(),
        val language: String = "",
        val isbn: String = "",
        val publisher: String = "",
        val cover: Bitmap? = null,
    )

    fun read(file: File, ext: String, fallbackTitle: String): Meta = try {
        when (ext) {
            "epub" -> epub(file, fallbackTitle)
            "pdf" -> pdf(file, fallbackTitle)
            "cbz" -> cbz(file, fallbackTitle)
            "fb2" -> fb2(file, fallbackTitle)
            else -> Meta(fallbackTitle)
        }
    } catch (e: Exception) {
        Meta(fallbackTitle)
    } catch (e: OutOfMemoryError) {
        Meta(fallbackTitle)
    }

    private class Item(val id: String, val href: String, val mediaType: String, val properties: String)

    private class Opf {
        var title = ""
        val creators = mutableListOf<String>()
        var description = ""
        val subjects = mutableListOf<String>()
        var language = ""
        var publisher = ""
        var isbn = ""
        var coverId: String? = null
        val manifest = mutableListOf<Item>()
    }

    private fun epub(file: File, fallback: String): Meta {
        ZipFile(file).use { zip ->
            val container = zip.getEntry("META-INF/container.xml") ?: return Meta(fallback)
            val opfPath = zip.getInputStream(container).use { rootfilePath(it) } ?: return Meta(fallback)
            val opfEntry = zip.getEntry(opfPath) ?: return Meta(fallback)
            val opf = zip.getInputStream(opfEntry).use { parseOpf(it) }
            val baseDir = opfPath.substringBeforeLast('/', "")

            var cover: Bitmap? = null
            val coverItem = opf.manifest.firstOrNull { opf.coverId != null && it.id == opf.coverId }
                ?: opf.manifest.firstOrNull { it.properties.contains("cover-image") }
                ?: opf.manifest.firstOrNull { it.id.contains("cover", ignoreCase = true) && it.mediaType.startsWith("image/") }
            if (coverItem != null) {
                val entry = zip.getEntry(resolve(baseDir, coverItem.href))
                if (entry != null) {
                    val bytes = zip.getInputStream(entry).use { it.readBytes() }
                    cover = decodeSampled(bytes)
                }
            }
            return Meta(
                title = opf.title.ifBlank { fallback },
                author = opf.creators.joinToString(", "),
                description = cleanHtml(opf.description),
                categories = opf.subjects.take(8),
                language = opf.language,
                isbn = opf.isbn,
                publisher = opf.publisher,
                cover = cover,
            )
        }
    }

    internal fun rootfilePath(stream: InputStream): String? {
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(stream, null)
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && p.name.substringAfter(':') == "rootfile") {
                return p.getAttributeValue(null, "full-path")
            }
            ev = p.next()
        }
        return null
    }

    private fun parseOpf(stream: InputStream): Opf {
        val opf = Opf()
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(stream, null)
        try {
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    when (p.name.substringAfter(':').lowercase()) {
                        "title" -> if (opf.title.isEmpty()) opf.title = p.nextText().trim()
                        "creator" -> {
                            val s = p.nextText().trim()
                            if (s.isNotEmpty()) opf.creators.add(s)
                        }
                        "description" -> if (opf.description.isEmpty()) opf.description = p.nextText().trim()
                        "subject" -> {
                            val s = p.nextText().trim()
                            if (s.isNotEmpty()) opf.subjects.add(s)
                        }
                        "language" -> if (opf.language.isEmpty()) opf.language = p.nextText().trim()
                        "publisher" -> if (opf.publisher.isEmpty()) opf.publisher = p.nextText().trim()
                        "identifier" -> {
                            val s = p.nextText()
                            if (opf.isbn.isEmpty()) opf.isbn = isbnFrom(s) ?: ""
                        }
                        "meta" -> if (p.getAttributeValue(null, "name") == "cover") {
                            opf.coverId = p.getAttributeValue(null, "content")
                        }
                        "item" -> opf.manifest.add(
                            Item(
                                p.getAttributeValue(null, "id") ?: "",
                                p.getAttributeValue(null, "href") ?: "",
                                p.getAttributeValue(null, "media-type") ?: "",
                                p.getAttributeValue(null, "properties") ?: "",
                            )
                        )
                    }
                }
                ev = p.next()
            }
        } catch (e: Exception) {
            // keep whatever was read before the problem
        }
        return opf
    }

    private fun isbnFrom(raw: String): String? {
        val s = raw.trim().lowercase().removePrefix("urn:isbn:").replace("-", "").replace(" ", "")
        return if (Regex("^(97[89])?\\d{9}[\\dx]$").matches(s)) s.uppercase() else null
    }

    private fun cleanHtml(s: String): String {
        if (s.isBlank()) return ""
        return Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY).toString().trim()
    }

    internal fun resolve(base: String, href: String): String {
        val decoded = Uri.decode(href.substringBefore('#'))
        val parts = (if (base.isEmpty()) decoded else "$base/$decoded").split('/')
        val out = ArrayList<String>()
        for (seg in parts) {
            if (seg.isEmpty() || seg == ".") continue
            if (seg == "..") {
                if (out.isNotEmpty()) out.removeAt(out.size - 1)
            } else {
                out.add(seg)
            }
        }
        return out.joinToString("/")
    }

    private fun decodeSampled(bytes: ByteArray, maxSide: Int = 600): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun cbz(file: File, fallback: String): Meta {
        val book = CbzBook.open(file) ?: return Meta(fallback)
        val bmp = book.decode(0, 600)
        book.close()
        return Meta(fallback, cover = bmp)
    }

    private fun fb2(file: File, fallback: String): Meta {
        val head = String(file.inputStream().use { it.readBytes().copyOf(minOf(20000, file.length().toInt())) }, Charsets.UTF_8)
        val title = Regex("<book-title>(.*?)</book-title>", RegexOption.DOT_MATCHES_ALL).find(head)?.groupValues?.get(1)?.trim()
        val first = Regex("<first-name>(.*?)</first-name>").find(head)?.groupValues?.get(1)?.trim() ?: ""
        val last = Regex("<last-name>(.*?)</last-name>").find(head)?.groupValues?.get(1)?.trim() ?: ""
        val lang = Regex("<lang>(.*?)</lang>").find(head)?.groupValues?.get(1)?.trim() ?: ""
        return Meta(title?.takeIf { it.isNotEmpty() } ?: fallback, author = "$first $last".trim(), language = lang)
    }

    private fun pdf(file: File, fallback: String): Meta {
        var cover: Bitmap? = null
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            val renderer = PdfRenderer(pfd)
            try {
                if (renderer.pageCount > 0) {
                    val page = renderer.openPage(0)
                    try {
                        val w = 540
                        val h = (w * page.height.toFloat() / page.width.toFloat()).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        cover = bmp
                    } finally {
                        page.close()
                    }
                }
            } finally {
                renderer.close()
            }
        } finally {
            pfd.close()
        }
        return Meta(fallback, cover = cover)
    }
}
