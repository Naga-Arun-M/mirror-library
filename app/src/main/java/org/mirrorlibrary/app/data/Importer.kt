package org.mirrorlibrary.app.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.util.UUID

/** Copies chosen files into private app storage, reads their metadata, and files them in the library. */
class Importer(private val context: Context, private val dao: LibraryDao) {

    class Result {
        var added = 0
        var duplicates = 0
        var unsupported = 0
        var failed = 0

        fun summary(): String {
            val parts = mutableListOf<String>()
            parts.add(if (added == 1) "1 book added" else "$added books added")
            if (duplicates > 0) parts.add("$duplicates already in library")
            if (unsupported > 0) parts.add("$unsupported skipped (format not supported yet)")
            if (failed > 0) parts.add("$failed failed")
            return parts.joinToString(" · ")
        }
    }

    private val supported = setOf("epub", "pdf", "txt", "md", "html", "htm", "cbz", "fb2")

    suspend fun importUris(uris: List<Uri>): Result {
        val r = Result()
        for (u in uris) importOne(u, r)
        return r
    }

    suspend fun importTree(tree: Uri): Result {
        val r = Result()
        val root = DocumentFile.fromTreeUri(context, tree)
        if (root != null) walk(root, r)
        return r
    }

    private suspend fun walk(dir: DocumentFile, r: Result) {
        for (f in dir.listFiles()) {
            if (f.isDirectory) walk(f, r) else importOne(f.uri, r)
        }
    }

    private suspend fun importOne(uri: Uri, r: Result) {
        var name = uri.lastPathSegment ?: "book"
        var size = 0L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { c ->
                if (c.moveToFirst()) {
                    c.getString(0)?.let { name = it }
                    if (!c.isNull(1)) size = c.getLong(1)
                }
            }
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext !in supported) {
            r.unsupported++
            return
        }
        val key = "$size:$name"
        if (dao.countByKey(key) > 0) {
            r.duplicates++
            return
        }
        try {
            val booksDir = File(context.filesDir, "books").apply { mkdirs() }
            val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
            val id = UUID.randomUUID().toString().take(8)
            val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val dest = File(booksDir, "${id}_$safe")
            val input = context.contentResolver.openInputStream(uri)
            if (input == null) {
                r.failed++
                return
            }
            input.use { i -> dest.outputStream().use { o -> i.copyTo(o) } }

            val format = when (ext) {
                "md" -> "txt"
                "htm" -> "html"
                else -> ext
            }
            val meta = MetadataExtractor.read(dest, ext, fallbackTitle(name))
            var coverPath: String? = null
            val cover = meta.cover
            if (cover != null) {
                val cf = File(coversDir, "$id.jpg")
                cf.outputStream().use { cover.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                coverPath = cf.absolutePath
            }
            dao.insertBook(
                BookEntity(
                    title = meta.title,
                    author = meta.author,
                    description = meta.description,
                    categories = meta.categories.joinToString(", "),
                    language = meta.language,
                    isbn = meta.isbn,
                    publisher = meta.publisher,
                    format = format,
                    filePath = dest.absolutePath,
                    coverPath = coverPath,
                    contentKey = key,
                    addedAt = System.currentTimeMillis(),
                )
            )
            r.added++
        } catch (e: Exception) {
            r.failed++
        }
    }

    private fun fallbackTitle(fileName: String): String =
        fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim().ifEmpty { "Untitled" }
}
