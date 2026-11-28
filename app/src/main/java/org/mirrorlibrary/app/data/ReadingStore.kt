package org.mirrorlibrary.app.data

import android.content.Context
import kotlin.math.abs

data class Bookmark(val location: String, val label: String, val time: Long)
data class TocItem(val title: String, val loc: String)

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
