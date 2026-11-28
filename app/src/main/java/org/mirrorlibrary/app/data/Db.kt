package org.mirrorlibrary.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String = "",
    val description: String = "",
    /** Comma separated. */
    val categories: String = "",
    val language: String = "",
    val isbn: String = "",
    val publisher: String = "",
    /** epub, pdf, txt, html */
    val format: String,
    val filePath: String,
    val coverPath: String? = null,
    val contentKey: String = "",
    val progress: Float = 0f,
    val addedAt: Long = 0,
    val lastOpenedAt: Long = 0,
)

@Entity(tableName = "shelves")
data class ShelfEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Reserved for nested shelves. */
    val parentId: Long? = null,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "book_shelf",
    primaryKeys = ["bookId", "shelfId"],
    foreignKeys = [
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ShelfEntity::class, parentColumns = ["id"], childColumns = ["shelfId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("shelfId")],
)
data class BookShelfRef(val bookId: Long, val shelfId: Long)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM books ORDER BY addedAt DESC")
    fun books(): Flow<List<BookEntity>>

    @Query("SELECT b.* FROM books b JOIN book_shelf r ON r.bookId = b.id WHERE r.shelfId = :shelfId ORDER BY b.addedAt DESC")
    fun booksInShelf(shelfId: Long): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id")
    fun book(id: Long): Flow<BookEntity?>

    @Query(
        "SELECT * FROM books WHERE title LIKE '%' || :q || '%' OR author LIKE '%' || :q || '%' " +
            "OR categories LIKE '%' || :q || '%' ORDER BY title"
    )
    fun search(q: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE lastOpenedAt > 0 AND progress < 0.98 ORDER BY lastOpenedAt DESC LIMIT 12")
    fun recent(): Flow<List<BookEntity>>

    @Query("UPDATE books SET progress = :p, lastOpenedAt = :t WHERE id = :id")
    suspend fun setProgress(id: Long, p: Float, t: Long)

    @Query("SELECT COUNT(*) FROM books WHERE contentKey = :key")
    suspend fun countByKey(key: String): Int

    @Insert suspend fun insertBook(b: BookEntity): Long
    @Update suspend fun updateBook(b: BookEntity)
    @Delete suspend fun deleteBook(b: BookEntity)

    @Query("SELECT * FROM shelves ORDER BY sortOrder, id")
    fun shelves(): Flow<List<ShelfEntity>>

    @Insert suspend fun insertShelf(s: ShelfEntity): Long
    @Update suspend fun updateShelf(s: ShelfEntity)
    @Delete suspend fun deleteShelf(s: ShelfEntity)

    @Query("SELECT shelfId FROM book_shelf WHERE bookId = :bookId")
    fun shelfIdsForBook(bookId: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addToShelf(ref: BookShelfRef)

    @Query("DELETE FROM book_shelf WHERE bookId = :bookId AND shelfId = :shelfId")
    suspend fun removeFromShelf(bookId: Long, shelfId: Long)
}

@Database(
    entities = [BookEntity::class, ShelfEntity::class, BookShelfRef::class],
    version = 1,
    exportSchema = false,
)
abstract class LibraryDb : RoomDatabase() {
    abstract fun dao(): LibraryDao

    companion object {
        @Volatile private var instance: LibraryDb? = null
        fun get(context: Context): LibraryDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, LibraryDb::class.java, "library.db")
                .build().also { instance = it }
        }
    }
}
