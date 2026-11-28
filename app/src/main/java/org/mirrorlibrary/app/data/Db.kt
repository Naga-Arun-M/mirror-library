package org.mirrorlibrary.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sections")
data class SectionEntity(
    @PrimaryKey val id: String,
    val numeral: String,
    val title: String,
    val kanji: String,
    val reading: String,
    val tagline: String,
    val asks: String,
    /** "term|definition" per line */
    val keyTerms: String,
    val faces: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "subsections",
    foreignKeys = [ForeignKey(entity = SectionEntity::class, parentColumns = ["id"], childColumns = ["sectionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sectionId")],
)
data class SubsectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sectionId: String,
    val title: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "books",
    foreignKeys = [ForeignKey(entity = SubsectionEntity::class, parentColumns = ["id"], childColumns = ["subsectionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subsectionId")],
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subsectionId: Long,
    val title: String,
    val author: String,
    /** BookRole.name */
    val role: String,
    val why: String,
    val progress: Float = 0f,
    val sortOrder: Int,
)

data class SectionCount(val sectionId: String, val n: Int)

data class BookHit(val id: Long, val title: String, val author: String, val subsectionId: Long)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM sections ORDER BY sortOrder")
    fun sections(): Flow<List<SectionEntity>>

    @Query("SELECT * FROM sections WHERE id = :id")
    fun section(id: String): Flow<SectionEntity?>

    @Query("SELECT * FROM subsections WHERE sectionId = :sectionId ORDER BY sortOrder")
    fun subsections(sectionId: String): Flow<List<SubsectionEntity>>

    @Query("SELECT * FROM subsections WHERE id = :id")
    fun subsection(id: Long): Flow<SubsectionEntity?>

    @Query("SELECT * FROM books WHERE subsectionId = :subId ORDER BY sortOrder")
    fun books(subId: Long): Flow<List<BookEntity>>

    @Query(
        "SELECT ss.sectionId AS sectionId, COUNT(b.id) AS n FROM books b " +
            "JOIN subsections ss ON b.subsectionId = ss.id WHERE b.role != 'SET_ASIDE' GROUP BY ss.sectionId"
    )
    fun bookCounts(): Flow<List<SectionCount>>

    @Query(
        "SELECT ss.id AS subId, COUNT(b.id) AS n FROM subsections ss " +
            "LEFT JOIN books b ON b.subsectionId = ss.id WHERE ss.sectionId = :sectionId GROUP BY ss.id"
    )
    fun subsectionCounts(sectionId: String): Flow<List<SubCount>>

    @Query(
        "SELECT id, title, author, subsectionId FROM books " +
            "WHERE title LIKE '%' || :q || '%' OR author LIKE '%' || :q || '%' ORDER BY title LIMIT 40"
    )
    fun search(q: String): Flow<List<BookHit>>

    @Query("SELECT COUNT(*) FROM sections")
    suspend fun sectionTotal(): Int

    @Insert suspend fun insertSection(s: SectionEntity)
    @Insert suspend fun insertSubsection(s: SubsectionEntity): Long
    @Insert suspend fun insertBook(b: BookEntity): Long
}

data class SubCount(val subId: Long, val n: Int)

@Database(
    entities = [SectionEntity::class, SubsectionEntity::class, BookEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LibraryDb : RoomDatabase() {
    abstract fun dao(): LibraryDao

    companion object {
        @Volatile private var instance: LibraryDb? = null
        fun get(context: Context): LibraryDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, LibraryDb::class.java, "mirror_library.db")
                .build().also { instance = it }
        }
    }
}
