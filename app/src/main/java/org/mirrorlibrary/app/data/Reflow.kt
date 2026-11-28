package org.mirrorlibrary.app.data

import java.io.File

class TocEntry(val title: String, val spineIndex: Int)

/** Anything we can lay out as reflowable pages: an EPUB, or plain text turned into chapters. */
interface ReflowSource {
    /** Virtual paths of the chapters, in reading order. */
    val spine: List<String>
    val toc: List<TocEntry>
    fun open(path: String): ByteArray?
    fun titleFor(chapter: Int): String
    fun close()
}

class TextBook private constructor(private val chunks: List<String>) : ReflowSource {
    override val spine: List<String> = chunks.indices.map { "part$it.html" }
    override val toc: List<TocEntry> = chunks.indices.map { TocEntry("Part ${it + 1}", it) }

    override fun open(path: String): ByteArray? {
        val idx = path.removePrefix("part").removeSuffix(".html").toIntOrNull() ?: return null
        if (idx !in chunks.indices) return null
        return ("<html><head><meta charset=\"utf-8\"></head><body>" + chunks[idx] + "</body></html>").toByteArray()
    }

    override fun titleFor(chapter: Int) = "Part ${chapter + 1}"
    override fun close() {}

    companion object {
        fun fromFile(file: File, format: String): TextBook? {
            var raw = file.readText(Charsets.UTF_8)
            if (format == "fb2") {
                raw = raw.replace(Regex("(?s)<binary.*?</binary>"), "")
                    .replace(Regex("</(p|title|subtitle|v|empty-line)>"), "\n\n")
                raw = android.text.Html.fromHtml(raw, android.text.Html.FROM_HTML_MODE_LEGACY).toString()
            } else if (format == "html") {
                raw = android.text.Html.fromHtml(raw, android.text.Html.FROM_HTML_MODE_LEGACY).toString()
            }
            val paras = raw.replace("\r\n", "\n").split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }
            if (paras.isEmpty()) return null
            val chunks = mutableListOf<String>()
            val sb = StringBuilder()
            for (p in paras) {
                val lines = p.split("\n")
                val avg = lines.sumOf { it.length } / lines.size
                val joined = if (avg >= 55) lines.joinToString(" ") { it.trim() } else lines.joinToString("<br>") { esc(it.trim()) }
                sb.append("<p>").append(if (avg >= 55) esc(joined) else joined).append("</p>")
                if (sb.length > 18_000) {
                    chunks.add(sb.toString())
                    sb.setLength(0)
                }
            }
            if (sb.isNotEmpty()) chunks.add(sb.toString())
            return TextBook(chunks)
        }

        private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    }
}
