package org.mirrorlibrary.app

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.mirrorlibrary.app.data.*

class LibraryViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = LibraryDb.get(app).dao()
    private val importer = Importer(app, dao)
    val settings = AppSettings(app)

    var importStatus by mutableStateOf<String?>(null)
        private set

    init {
        app.deleteDatabase("mirror_library.db")
    }

    val books = dao.books().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val recent = dao.recent().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val shelves = dao.shelves().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun libraryFlow(shelfId: Long?, q: String): Flow<List<BookEntity>> = when {
        q.isNotEmpty() -> dao.search(q)
        shelfId != null -> dao.booksInShelf(shelfId)
        else -> dao.books()
    }

    fun book(id: Long): Flow<BookEntity?> = dao.book(id)
    fun shelfIds(bookId: Long): Flow<List<Long>> = dao.shelfIdsForBook(bookId)

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        runImport("Importing…") { importer.importUris(uris) }
    }

    fun importDownloaded(file: java.io.File) {
        runImport("Adding ${file.nameWithoutExtension}…") {
            val r = importer.importUris(listOf(Uri.fromFile(file)))
            file.delete()
            r
        }
    }

    fun importFolder(uri: Uri) = runImport("Scanning folder…") { importer.importTree(uri) }

    private fun runImport(startMsg: String, work: suspend () -> Importer.Result) {
        viewModelScope.launch(Dispatchers.IO) {
            importStatus = startMsg
            val r = try {
                work().summary()
            } catch (e: Exception) {
                "Import failed"
            }
            importStatus = r
            delay(4_000)
            if (importStatus == r) importStatus = null
        }
    }

    fun createShelf(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) { dao.insertShelf(ShelfEntity(name = n)) }
    }

    fun renameShelf(shelf: ShelfEntity, name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) { dao.updateShelf(shelf.copy(name = n)) }
    }

    fun deleteShelf(shelf: ShelfEntity) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteShelf(shelf) }
    }

    fun toggleShelf(bookId: Long, shelfId: Long, on: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (on) dao.addToShelf(BookShelfRef(bookId, shelfId)) else dao.removeFromShelf(bookId, shelfId)
        }
    }

    fun saveProgress(id: Long, progress: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.setProgress(id, progress.coerceIn(0f, 1f), System.currentTimeMillis())
        }
    }

    fun saveDetails(book: BookEntity) {
        viewModelScope.launch(Dispatchers.IO) { dao.updateBook(book) }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteBook(book)
            File(book.filePath).delete()
            book.coverPath?.let { File(it).delete() }
        }
    }

    /** Copies the chosen picture into app-private storage so it survives the picker's temporary access. */
    fun saveProfileImage(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val resolver = getApplication<Application>().contentResolver
            resolver.openInputStream(uri)?.use { input ->
                settings.profileImageFile.outputStream().use { out -> input.copyTo(out) }
            }
            settings.bumpProfileImage()
        }
    }
}
