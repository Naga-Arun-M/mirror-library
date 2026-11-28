package org.mirrorlibrary.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.mirrorlibrary.app.data.*

class LibraryViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = LibraryDb.get(app).dao()

    init {
        viewModelScope.launch(Dispatchers.IO) { dao.seedIfEmpty() }
    }

    val sections = dao.sections().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val counts = dao.bookCounts().map { list -> list.associate { it.sectionId to it.n } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun section(id: String): Flow<SectionEntity?> = dao.section(id)
    fun subsections(sectionId: String): Flow<List<SubsectionEntity>> = dao.subsections(sectionId)
    fun subsectionCounts(sectionId: String): Flow<Map<Long, Int>> =
        dao.subsectionCounts(sectionId).map { l -> l.associate { it.subId to it.n } }
    fun subsection(id: Long): Flow<SubsectionEntity?> = dao.subsection(id)
    fun books(subId: Long): Flow<List<BookEntity>> = dao.books(subId)
}
