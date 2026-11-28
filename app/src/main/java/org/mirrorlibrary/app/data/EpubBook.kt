package org.mirrorlibrary.app.data

import android.util.Xml
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile
import org.xmlpull.v1.XmlPullParser

/** An opened EPUB: its reading order (spine) and table of contents. The zip stays open until close(). */
class EpubBook private constructor(
    val zip: ZipFile,
    /** Zip paths of the chapters, in reading order. */
    override val spine: List<String>,
    override val toc: List<TocEntry>,
) : ReflowSource {

    override fun open(path: String): ByteArray? {
        val entry = zip.getEntry(path) ?: return null
        return try {
            zip.getInputStream(entry).use { it.readBytes() }
        } catch (e: Exception) {
            null
        }
    }

    override fun close() {
        try {
            zip.close()
        } catch (e: Exception) {
        }
    }

    override fun titleFor(chapter: Int): String {
        val exact = toc.firstOrNull { it.spineIndex == chapter }
        if (exact != null) return exact.title
        val before = toc.lastOrNull { it.spineIndex <= chapter }
        return before?.title ?: "Chapter ${chapter + 1}"
    }

    private class Item(val id: String, val href: String, val mediaType: String, val properties: String)

    companion object {
        fun open(file: File): EpubBook? {
            val zip = try {
                ZipFile(file)
            } catch (e: Exception) {
                return null
            }
            try {
                val container = zip.getEntry("META-INF/container.xml") ?: throw IllegalStateException()
                val opfPath = zip.getInputStream(container).use { MetadataExtractor.rootfilePath(it) }
                    ?: throw IllegalStateException()
                val opfEntry = zip.getEntry(opfPath) ?: throw IllegalStateException()
                val baseDir = opfPath.substringBeforeLast('/', "")

                val manifest = mutableListOf<Item>()
                val idrefs = mutableListOf<String>()
                var tocId: String? = null
                zip.getInputStream(opfEntry).use { stream ->
                    val p = Xml.newPullParser()
                    p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                    p.setInput(stream, null)
                    try {
                        var ev = p.eventType
                        while (ev != XmlPullParser.END_DOCUMENT) {
                            if (ev == XmlPullParser.START_TAG) {
                                when (p.name.substringAfter(':').lowercase()) {
                                    "item" -> manifest.add(
                                        Item(
                                            p.getAttributeValue(null, "id") ?: "",
                                            p.getAttributeValue(null, "href") ?: "",
                                            p.getAttributeValue(null, "media-type") ?: "",
                                            p.getAttributeValue(null, "properties") ?: "",
                                        )
                                    )
                                    "spine" -> tocId = p.getAttributeValue(null, "toc")
                                    "itemref" -> p.getAttributeValue(null, "idref")?.let { idrefs.add(it) }
                                }
                            }
                            ev = p.next()
                        }
                    } catch (e: Exception) {
                        // keep what we have
                    }
                }

                val byId = manifest.associateBy { it.id }
                val spine = idrefs.mapNotNull { byId[it] }
                    .filter { it.mediaType.contains("html") || it.mediaType.contains("xml") }
                    .map { MetadataExtractor.resolve(baseDir, it.href) }
                if (spine.isEmpty()) throw IllegalStateException()

                val toc = mutableListOf<TocEntry>()
                val navItem = manifest.firstOrNull { it.properties.split(" ").contains("nav") }
                val ncxItem = manifest.firstOrNull { it.id == tocId }
                    ?: manifest.firstOrNull { it.mediaType == "application/x-dtbncx+xml" }
                val tocItem = navItem ?: ncxItem
                if (tocItem != null) {
                    val tocPath = MetadataExtractor.resolve(baseDir, tocItem.href)
                    val tocDir = tocPath.substringBeforeLast('/', "")
                    val entry = zip.getEntry(tocPath)
                    if (entry != null) {
                        val raw = zip.getInputStream(entry).use {
                            if (tocItem === navItem) parseNav(it) else parseNcx(it)
                        }
                        for ((title, href) in raw) {
                            if (title.isBlank()) continue
                            val idx = spine.indexOf(MetadataExtractor.resolve(tocDir, href))
                            if (idx >= 0) toc.add(TocEntry(title, idx))
                        }
                    }
                }
                if (toc.isEmpty()) {
                    for (i in spine.indices) toc.add(TocEntry("Section ${i + 1}", i))
                }
                return EpubBook(zip, spine, toc)
            } catch (e: Exception) {
                try {
                    zip.close()
                } catch (x: Exception) {
                }
                return null
            }
        }

        private fun newParser(stream: InputStream): XmlPullParser {
            val p = Xml.newPullParser()
            p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            p.setInput(stream, null)
            return p
        }

        private fun parseNcx(stream: InputStream): List<Pair<String, String>> {
            val out = mutableListOf<Pair<String, String>>()
            try {
                val p = newParser(stream)
                var label: String? = null
                var inLabel = false
                var ev = p.eventType
                while (ev != XmlPullParser.END_DOCUMENT) {
                    if (ev == XmlPullParser.START_TAG) {
                        when (p.name.substringAfter(':').lowercase()) {
                            "navlabel" -> inLabel = true
                            "text" -> if (inLabel) label = p.nextText().trim()
                            "content" -> {
                                val src = p.getAttributeValue(null, "src")
                                val l = label
                                if (src != null && l != null) out.add(l to src)
                                label = null
                            }
                        }
                    } else if (ev == XmlPullParser.END_TAG && p.name.substringAfter(':').lowercase() == "navlabel") {
                        inLabel = false
                    }
                    ev = p.next()
                }
            } catch (e: Exception) {
            }
            return out
        }

        private fun parseNav(stream: InputStream): List<Pair<String, String>> {
            val out = mutableListOf<Pair<String, String>>()
            try {
                val p = newParser(stream)
                var inToc = false
                var ev = p.eventType
                while (ev != XmlPullParser.END_DOCUMENT) {
                    if (ev == XmlPullParser.START_TAG) {
                        val n = p.name.substringAfter(':').lowercase()
                        if (n == "nav") {
                            val type = p.getAttributeValue(null, "epub:type") ?: p.getAttributeValue(null, "type") ?: ""
                            inToc = type.contains("toc")
                        } else if (inToc && n == "a") {
                            val href = p.getAttributeValue(null, "href") ?: ""
                            val sb = StringBuilder()
                            var depth = 1
                            while (depth > 0) {
                                ev = p.next()
                                when (ev) {
                                    XmlPullParser.START_TAG -> depth++
                                    XmlPullParser.END_TAG -> depth--
                                    XmlPullParser.TEXT -> sb.append(p.text)
                                    XmlPullParser.END_DOCUMENT -> depth = 0
                                }
                            }
                            val title = sb.toString().trim().replace(Regex("\\s+"), " ")
                            if (href.isNotEmpty() && title.isNotEmpty()) out.add(title to href)
                        }
                    } else if (ev == XmlPullParser.END_TAG && p.name.substringAfter(':').lowercase() == "nav") {
                        inToc = false
                    }
                    ev = p.next()
                }
            } catch (e: Exception) {
            }
            return out
        }
    }
}
