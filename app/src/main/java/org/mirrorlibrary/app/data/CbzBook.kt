package org.mirrorlibrary.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.zip.ZipFile

/** A comic archive: a zip of page images. */
class CbzBook private constructor(private val zip: ZipFile, private val pages: List<String>) {
    val pageCount: Int get() = pages.size

    @Synchronized
    fun decode(index: Int, maxSide: Int): Bitmap? {
        val e = zip.getEntry(pages.getOrNull(index) ?: return null) ?: return null
        return try {
            val bytes = zip.getInputStream(e).use { it.readBytes() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) sample *= 2
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    fun close() {
        try {
            zip.close()
        } catch (e: Exception) {
        }
    }

    companion object {
        private val exts = setOf("jpg", "jpeg", "png", "webp", "gif")

        private fun natural(s: String): String =
            Regex("\\d+").replace(s.lowercase()) { it.value.padStart(8, '0') }

        fun open(file: File): CbzBook? = try {
            val zip = ZipFile(file)
            val names = zip.entries().toList()
                .filter { !it.isDirectory && it.name.substringAfterLast('.', "").lowercase() in exts && !it.name.contains("__MACOSX") }
                .map { it.name }
                .sortedBy { natural(it) }
            if (names.isEmpty()) {
                zip.close()
                null
            } else CbzBook(zip, names)
        } catch (e: Exception) {
            null
        }
    }
}
