package org.mirrorlibrary.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater
import java.util.zip.ZipInputStream

/** Reads .dict.dz files (gzip with a chunk table), so one entry can be read without unpacking everything. */
private class DictZip(private val file: File) {
    private var chunkLen = 0
    private var sizes = IntArray(0)
    private var offsets = LongArray(0)

    private fun u16(b: ByteArray, i: Int) = (b[i].toInt() and 0xff) or ((b[i + 1].toInt() and 0xff) shl 8)

    init {
        RandomAccessFile(file, "r").use { raf ->
            val h = ByteArray(10)
            raf.readFully(h)
            val flg = h[3].toInt()
            require(flg and 4 != 0)
            val xlen = raf.readUnsignedByte() or (raf.readUnsignedByte() shl 8)
            val extra = ByteArray(xlen)
            raf.readFully(extra)
            var p = 0
            while (p + 4 <= xlen) {
                val len = u16(extra, p + 2)
                if (extra[p] == 'R'.code.toByte() && extra[p + 1] == 'A'.code.toByte()) {
                    chunkLen = u16(extra, p + 6)
                    val cnt = u16(extra, p + 8)
                    sizes = IntArray(cnt) { u16(extra, p + 10 + 2 * it) }
                }
                p += 4 + len
            }
            if (flg and 8 != 0) while (raf.readUnsignedByte() != 0) { }
            if (flg and 16 != 0) while (raf.readUnsignedByte() != 0) { }
            if (flg and 2 != 0) raf.skipBytes(2)
            var pos = raf.filePointer
            offsets = LongArray(sizes.size)
            for (i in sizes.indices) {
                offsets[i] = pos
                pos += sizes[i]
            }
        }
    }

    fun read(off: Int, size: Int): ByteArray {
        val out = ByteArrayOutputStream()
        var remaining = size
        var pos = off
        RandomAccessFile(file, "r").use { raf ->
            while (remaining > 0) {
                val ci = pos / chunkLen
                if (ci >= sizes.size) break
                val inner = pos % chunkLen
                raf.seek(offsets[ci])
                val comp = ByteArray(sizes[ci])
                raf.readFully(comp)
                val inf = Inflater(true)
                inf.setInput(comp)
                val buf = ByteArray(chunkLen)
                var got = 0
                while (got < chunkLen && !inf.finished()) {
                    val r = inf.inflate(buf, got, chunkLen - got)
                    if (r == 0 && (inf.needsInput() || inf.needsDictionary())) break
                    got += r
                }
                inf.end()
                val take = minOf(remaining, got - inner)
                if (take <= 0) break
                out.write(buf, inner, take)
                remaining -= take
                pos += take
            }
        }
        return out.toByteArray()
    }
}

/** One StarDict dictionary (.ifo + .idx + .dict or .dict.dz). */
class StarDict private constructor(
    val name: String,
    private val lower: Array<String>,
    private val offs: IntArray,
    private val sizes: IntArray,
    private val dictFile: File,
    private val dz: DictZip?,
) {
    fun lookup(query: String): String? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        for (cand in candidates(q)) {
            var lo = 0
            var hi = lower.size - 1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                val c = lower[mid].compareTo(cand)
                if (c == 0) return read(mid)
                if (c < 0) lo = mid + 1 else hi = mid - 1
            }
        }
        return null
    }

    private fun candidates(q: String): List<String> {
        val out = mutableListOf(q)
        for (suf in listOf("'s", "ing", "ed", "es", "s", "ly")) {
            if (q.endsWith(suf) && q.length > suf.length + 2) out.add(q.removeSuffix(suf))
        }
        if (q.endsWith("ing") && q.length > 5) out.add(q.removeSuffix("ing") + "e")
        if (q.endsWith("ies") && q.length > 4) out.add(q.removeSuffix("ies") + "y")
        return out
    }

    private fun read(i: Int): String? = try {
        val bytes = if (dz != null) dz.read(offs[i], sizes[i]) else {
            RandomAccessFile(dictFile, "r").use { raf ->
                raf.seek(offs[i].toLong() and 0xFFFFFFFFL)
                val b = ByteArray(sizes[i])
                raf.readFully(b)
                b
            }
        }
        String(bytes, Charsets.UTF_8)
            .replace(Regex("(?s)<[^>]+>"), " ")
            .replace(Regex("[\\u0000-\\u0008\\u000B-\\u001F]"), " ")
            .replace(Regex("[ \\t]+"), " ")
            .trim()
    } catch (e: Exception) {
        null
    }

    companion object {
        fun load(dir: File): StarDict? = try {
            val ifo = dir.listFiles { f -> f.name.endsWith(".ifo") }?.firstOrNull() ?: return null
            val base = ifo.name.removeSuffix(".ifo")
            var bookName = base
            ifo.readLines().forEach { if (it.startsWith("bookname=")) bookName = it.removePrefix("bookname=").trim() }
            val idxFile = File(dir, "$base.idx").takeIf { it.exists() } ?: File(dir, "$base.idx.gz")
            val raw = if (idxFile.name.endsWith(".gz")) GZIPInputStream(idxFile.inputStream()).use { it.readBytes() } else idxFile.readBytes()
            val dzFile = File(dir, "$base.dict.dz")
            val dictFile = if (dzFile.exists()) dzFile else File(dir, "$base.dict")
            val words = ArrayList<String>()
            val o = ArrayList<Int>()
            val s = ArrayList<Int>()
            var i = 0
            while (i < raw.size) {
                var j = i
                while (j < raw.size && raw[j] != 0.toByte()) j++
                if (j + 8 >= raw.size + 0 && j + 9 > raw.size) break
                words.add(String(raw, i, j - i, Charsets.UTF_8).lowercase())
                fun be(p: Int) = ((raw[p].toInt() and 0xff) shl 24) or ((raw[p + 1].toInt() and 0xff) shl 16) or
                    ((raw[p + 2].toInt() and 0xff) shl 8) or (raw[p + 3].toInt() and 0xff)
                o.add(be(j + 1))
                s.add(be(j + 5))
                i = j + 9
            }
            val order = words.indices.sortedBy { words[it] }
            StarDict(
                bookName,
                Array(order.size) { words[order[it]] },
                IntArray(order.size) { o[order[it]] },
                IntArray(order.size) { s[order[it]] },
                dictFile,
                if (dictFile.name.endsWith(".dz")) DictZip(dictFile) else null,
            )
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }
}

object Dictionaries {
    private val cache = HashMap<String, StarDict?>()

    private fun root(context: Context) = File(context.filesDir, "dicts").apply { mkdirs() }

    fun names(context: Context): List<String> = root(context).listFiles()?.filter { it.isDirectory }?.map { it.name }?.sorted() ?: emptyList()

    fun delete(context: Context, name: String) {
        File(root(context), name).deleteRecursively()
        cache.remove(name)
    }

    /** Looks the word up in every installed dictionary. Returns dictionary name to definition. */
    fun lookup(context: Context, word: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        for (n in names(context)) {
            val d = synchronized(cache) { cache.getOrPut(n) { StarDict.load(File(root(context), n)) } } ?: continue
            val r = d.lookup(word)
            if (!r.isNullOrBlank()) out.add(d.name to r)
        }
        return out
    }

    private fun baseOf(name: String): String {
        for (suf in listOf(".dict.dz", ".idx.gz", ".dict", ".idx", ".ifo", ".syn")) if (name.endsWith(suf)) return name.removeSuffix(suf)
        return name.substringBeforeLast('.')
    }

    /** Accepts .ifo/.idx/.dict(.dz) files picked together, or a .zip containing them. Returns how many dictionaries were added. */
    fun import(context: Context, uris: List<Uri>): Int {
        var added = 0
        for (u in uris) {
            var name = "dictionary"
            context.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0)?.let { name = it }
            }
            val base = baseOf(name).replace(Regex("[^A-Za-z0-9._-]"), "_")
            if (name.endsWith(".zip")) {
                val dir = File(root(context), base).apply { mkdirs() }
                context.contentResolver.openInputStream(u)?.use { input ->
                    ZipInputStream(input).use { zin ->
                        var e = zin.nextEntry
                        while (e != null) {
                            val fn = e.name.substringAfterLast('/')
                            if (!e.isDirectory && (fn.endsWith(".ifo") || fn.endsWith(".idx") || fn.endsWith(".idx.gz") || fn.endsWith(".dict") || fn.endsWith(".dict.dz"))) {
                                File(dir, fn).outputStream().use { zin.copyTo(it) }
                            }
                            e = zin.nextEntry
                        }
                    }
                }
                cache.remove(base)
                added++
            } else if (name.endsWith(".ifo") || name.endsWith(".idx") || name.endsWith(".idx.gz") || name.endsWith(".dict") || name.endsWith(".dict.dz")) {
                val dir = File(root(context), base).apply { mkdirs() }
                context.contentResolver.openInputStream(u)?.use { input -> File(dir, name).outputStream().use { input.copyTo(it) } }
                cache.remove(base)
                if (name.endsWith(".ifo")) added++
            }
        }
        return added
    }
}
