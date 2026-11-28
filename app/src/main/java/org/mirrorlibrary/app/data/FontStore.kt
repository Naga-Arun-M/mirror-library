package org.mirrorlibrary.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** Fonts the reader can use, copied into private storage. */
object FontStore {
    fun dir(context: Context) = File(context.filesDir, "fonts").apply { mkdirs() }

    fun list(context: Context): List<String> =
        dir(context).listFiles()?.map { it.name }?.sorted() ?: emptyList()

    fun import(context: Context, uris: List<Uri>): Int {
        var n = 0
        for (u in uris) {
            var name = "font.ttf"
            context.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0)?.let { name = it }
            }
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext != "ttf" && ext != "otf" && ext != "woff" && ext != "woff2") continue
            val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            context.contentResolver.openInputStream(u)?.use { i -> File(dir(context), safe).outputStream().use { i.copyTo(it) } }
            n++
        }
        return n
    }

    fun delete(context: Context, name: String) {
        File(dir(context), name).delete()
    }
}
