package org.mirrorlibrary.app.data

import android.content.Context
import kotlin.math.abs

data class Bookmark(val location: String, val label: String, val time: Long)
data class TocItem(val title: String, val loc: String)
data class Highlight(val id: Long, val chapter: Int, val start: Int, val end: Int, val text: String, val note: String)

/**
 * Where you stopped and your bookmarks, per book. Locations look like:
 * "e:chapter:percent" (EPUB), "p:page" (PDF), "t:paragraph" (text).
 */
class ReadingStore(context: Context) {
    private val prefs = context.getSharedPreferences("reading", Context.MODE_PRIVATE)

    fun position(bookId: Long): String? = prefs.getString("pos_$bookId", null)

    fun savePosition(bookId: Long, loc: String) {
        prefs.edit().putString("pos_$bookId", loc).apply()
    }

    fun highlights(bookId: Long): List<Highlight> {
        val raw = prefs.getString("hl_$bookId", "") ?: ""
        return raw.split("\n").mapNotNull { line ->
            val f = line.split("\t")
            if (f.size < 6) null else {
                val id = f[0].toLongOrNull()
                val ch = f[1].toIntOrNull()
                val st = f[2].toIntOrNull()
                val en = f[3].toIntOrNull()
                if (id == null || ch == null || st == null || en == null) null else Highlight(id, ch, st, en, f[4], f[5])
            }
        }
    }

    fun saveHighlights(bookId: Long, list: List<Highlight>) {
        fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ')
        val raw = list.joinToString("\n") { "${it.id}\t${it.chapter}\t${it.start}\t${it.end}\t${clean(it.text)}\t${clean(it.note)}" }
        prefs.edit().putString("hl_$bookId", raw).apply()
    }

    fun seconds(bookId: Long): Long = prefs.getLong("secs_$bookId", 0L)

    private fun today(): String = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())

    fun addSeconds(bookId: Long, s: Long) {
        val day = "day_" + today()
        prefs.edit().putLong("secs_$bookId", seconds(bookId) + s).putLong(day, prefs.getLong(day, 0L) + s).apply()
    }

    fun daySeconds(offsetDays: Int): Long {
        val c = java.util.Calendar.getInstance()
        c.add(java.util.Calendar.DAY_OF_YEAR, -offsetDays)
        val key = "day_" + java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(c.time)
        return prefs.getLong(key, 0L)
    }

    fun totalSeconds(): Long = prefs.all.entries.filter { it.key.startsWith("secs_") }.sumOf { (it.value as? Long) ?: 0L }

    fun bookmarks(bookId: Long): List<Bookmark> {
        val raw = prefs.getString("bm_$bookId", "") ?: ""
        return raw.split("\n").mapNotNull { line ->
            val f = line.split("\t")
            if (f.size < 3) null else Bookmark(f[0], f[1], f[2].toLongOrNull() ?: 0L)
        }
    }

    fun saveBookmarks(bookId: Long, list: List<Bookmark>) {
        val raw = list.joinToString("\n") {
            it.location + "\t" + it.label.replace('\t', ' ').replace('\n', ' ') + "\t" + it.time
        }
        prefs.edit().putString("bm_$bookId", raw).apply()
    }
}

/** True when two locations are close enough to count as the same bookmark. */
fun sameSpot(a: String, b: String): Boolean {
    val x = a.split(":")
    val y = b.split(":")
    if (x.size < 2 || y.size < 2 || x[0] != y[0] || x[1] != y[1]) return false
    if (x[0] == "e") {
        val px = x.getOrNull(2)?.toIntOrNull() ?: 0
        val py = y.getOrNull(2)?.toIntOrNull() ?: 0
        return abs(px - py) <= 3
    }
    return true
}
