package org.mirrorlibrary.app.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File

/** PdfRenderer allows one open page at a time, so every call is serialised. */
class PdfDoc private constructor(
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val key: String,
) {
    private var closed = false
    val pageCount: Int = renderer.pageCount

    @Synchronized
    fun render(index: Int, width: Int): Bitmap {
        check(!closed)
        val page = renderer.openPage(index)
        try {
            val h = (width * page.height.toFloat() / page.width.toFloat()).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bmp
        } finally {
            page.close()
        }
    }

    @Synchronized
    fun close() {
        if (closed) return
        closed = true
        try {
            renderer.close()
            pfd.close()
        } catch (e: Exception) {
        }
    }

    companion object {
        fun open(file: File): PdfDoc? = try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            try {
                PdfDoc(pfd, PdfRenderer(pfd), file.absolutePath)
            } catch (e: Exception) {
                pfd.close()
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
