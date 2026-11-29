package org.mirrorlibrary.app.data

import android.util.Xml
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import org.xmlpull.v1.XmlPullParser

class OpdsEntry(
    val title: String,
    val author: String,
    val navUrl: String?,
    val downloads: List<Pair<String, String>>,
)

class OpdsFeed(
    val title: String,
    val entries: List<OpdsEntry>,
    val next: String?,
    val searchTemplate: String?,
)

/** Minimal OPDS 1.x reader: plain HTTP, no accounts, nothing stored. */
object Opds {
    val defaults = listOf(
        "Project Gutenberg" to "https://m.gutenberg.org/ebooks.opds/",
        "Standard Ebooks" to "https://standardebooks.org/feeds/opds",
    )

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "TheMirrorLibrary/0.6 (open source reader)")
        c.setRequestProperty("Accept", "application/atom+xml, application/xml, */*")
        return c
    }

    private fun resolve(base: String, href: String): String = try {
        URI(base).resolve(href).toString()
    } catch (e: Exception) {
        href
    }

    fun fetch(url: String): OpdsFeed {
        val c = open(url)
        try {
            val p = Xml.newPullParser()
            p.setInput(c.inputStream, null)
            var feedTitle = ""
            val entries = mutableListOf<OpdsEntry>()
            var next: String? = null
            var search: String? = null
            var inEntry = false
            var eTitle = ""
            var eAuthor = ""
            var eNav: String? = null
            val eDl = mutableListOf<Pair<String, String>>()
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    when (p.name) {
                        "entry" -> {
                            inEntry = true
                            eTitle = ""
                            eAuthor = ""
                            eNav = null
                            eDl.clear()
                        }
                        "title" -> {
                            val t = p.nextText().trim()
                            if (inEntry) eTitle = t else if (feedTitle.isEmpty()) feedTitle = t
                        }
                        "name" -> if (inEntry && eAuthor.isEmpty()) eAuthor = p.nextText().trim()
                        "link" -> {
                            val rel = p.getAttributeValue(null, "rel") ?: ""
                            val href = p.getAttributeValue(null, "href") ?: ""
                            val type = p.getAttributeValue(null, "type") ?: ""
                            if (href.isNotEmpty()) {
                                val abs = resolve(url, href)
                                if (inEntry) {
                                    if (rel.startsWith("http://opds-spec.org/acquisition")) eDl.add(type to abs)
                                    else if (type.contains("opds-catalog") || (type.contains("atom+xml") && rel != "alternate" && !rel.contains("image"))) {
                                        if (eNav == null) eNav = abs
                                    }
                                } else {
                                    if (rel == "next") next = abs
                                    if (rel == "search" && type.contains("atom") && href.contains("{searchTerms}")) {
                                        search = URI(url).resolve(href.replace("{searchTerms}", "SEARCHTERMS")).toString().replace("SEARCHTERMS", "{searchTerms}")
                                    }
                                }
                            }
                        }
                    }
                } else if (ev == XmlPullParser.END_TAG && p.name == "entry") {
                    inEntry = false
                    entries.add(OpdsEntry(eTitle, eAuthor, if (eDl.isEmpty()) eNav else null, eDl.toList()))
                }
                ev = p.next()
            }
            return OpdsFeed(feedTitle, entries, next, search)
        } finally {
            c.disconnect()
        }
    }

    private fun extFor(type: String): String? = when {
        type.contains("epub") -> "epub"
        type.contains("pdf") -> "pdf"
        type.contains("cbz") || type.contains("comicbook+zip") -> "cbz"
        type.contains("fb2") -> "fb2"
        else -> null
    }

    /** Picks the best readable file, downloads it to [dir], returns it (or null if none is supported). */
    fun download(e: OpdsEntry, dir: File): File? {
        val order = listOf("epub", "pdf", "cbz", "fb2")
        val pick = e.downloads.mapNotNull { (t, u) -> extFor(t)?.let { it to u } }.minByOrNull { order.indexOf(it.first) } ?: return null
        val safe = e.title.replace(Regex("[^A-Za-z0-9 ._-]"), "_").take(80).trim().ifEmpty { "book" }
        val out = File(dir.apply { mkdirs() }, "$safe.${pick.first}")
        val c = open(pick.second)
        try {
            c.inputStream.use { i -> out.outputStream().use { i.copyTo(it) } }
        } finally {
            c.disconnect()
        }
        return out
    }

    /** Downloads a direct link to a book file. Returns null if it is not a supported format. */
    fun downloadUrl(url: String, dir: File): File? {
        val raw = java.net.URLDecoder.decode(url.substringBefore('?').substringAfterLast('/'), "UTF-8")
        val ext = raw.substringAfterLast('.', "").lowercase()
        if (ext !in setOf("epub", "pdf", "cbz", "fb2", "txt", "html", "htm", "md")) return null
        val out = File(dir.apply { mkdirs() }, raw.replace(Regex("[^A-Za-z0-9 ._-]"), "_").take(100))
        val c = open(url)
        try {
            c.inputStream.use { i -> out.outputStream().use { i.copyTo(it) } }
        } finally {
            c.disconnect()
        }
        return out
    }
}
