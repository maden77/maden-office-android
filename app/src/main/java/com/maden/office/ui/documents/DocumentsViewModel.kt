package com.maden.office.ui.documents

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.maden.office.data.DocumentEntity
import com.maden.office.data.DocumentRepository
import com.maden.office.data.SheetCsv
import com.maden.office.data.SlidesCodec
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DocUiState(
    val items: List<DocumentEntity> = emptyList(),
    val selectedId: Long? = null,
    val showAddDialog: Boolean = false
)

class DocumentsViewModel(private val repository: DocumentRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(DocUiState())
    val uiState: StateFlow<DocUiState> = _uiState.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val filteredItems: StateFlow<List<DocumentEntity>> =
        combine(_uiState, _query) { state, q ->
            if (q.isBlank()) {
                state.items
            } else {
                state.items.filter {
                    it.title.contains(q, ignoreCase = true) ||
                        it.content.contains(q, ignoreCase = true)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            repository.documents.collect { list ->
                _uiState.update { it.copy(items = list) }
            }
        }
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun openAddDialog(show: Boolean) = _uiState.update { it.copy(showAddDialog = show) }

    fun addDocument(title: String, kind: String) = viewModelScope.launch {
        repository.add(title.ifBlank { "Tanpa Judul" }, kind)
        _uiState.update { it.copy(showAddDialog = false) }
    }

    fun importDocument(title: String, content: String, kind: String) = viewModelScope.launch {
        val id = repository.add(title, kind)
        repository.updateContent(id, content)
        _uiState.update { it.copy(showAddDialog = false, selectedId = id) }
    }

    fun open(id: Long) = _uiState.update { it.copy(selectedId = id) }

    fun back() = _uiState.update { it.copy(selectedId = null) }

    fun updateContent(id: Long, content: String) = viewModelScope.launch {
        repository.updateContent(id, content)
    }

    fun delete(document: DocumentEntity) = viewModelScope.launch {
        repository.delete(document)
        _uiState.update { it.copy(selectedId = null) }
    }

    // ----- Spreadsheet (CSV) -----

    fun updateSheetCell(doc: DocumentEntity, row: Int, col: Int, value: String) =
        viewModelScope.launch {
            val rows = SheetCsv.parse(doc.content)
            if (row in rows.indices && col in rows[row].indices) {
                rows[row][col] = value
                repository.updateContent(doc.id, SheetCsv.write(rows))
            }
        }

    fun importSheet(title: String, csv: String) = viewModelScope.launch {
        val id = repository.add(title, "SHEET")
        repository.updateContent(
            id,
            csv.ifBlank { SheetCsv.write(List(SheetCsv.ROWS) { List(SheetCsv.COLS) { "" } }) }
        )
        _uiState.update { it.copy(showAddDialog = false, selectedId = id) }
    }

    // ----- Pembaca DOCX / XLSX ringan -----

    fun importOfficeText(kind: String, title: String, text: String) = viewModelScope.launch {
        val id = repository.add(title, kind)
        repository.updateContent(id, text)
        _uiState.update { it.copy(showAddDialog = false, selectedId = id) }
    }

    fun importPdf(context: Context, uri: Uri, title: String) = viewModelScope.launch {
        val id = repository.add(title, "PDF")
        val dir = File(context.filesDir, "pdf")
        dir.mkdirs()
        val dest = File(dir, "$id.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        repository.updateContent(id, dest.absolutePath)
        _uiState.update { it.copy(showAddDialog = false, selectedId = id) }
    }

    // ----- Presentasi (slide) -----

    fun addSlide(doc: DocumentEntity) = viewModelScope.launch {
        val slides = SlidesCodec.parse(doc.content)
        slides.add(SlidesCodec.Slide("", ""))
        repository.updateContent(doc.id, SlidesCodec.write(slides))
    }

    fun updateSlide(doc: DocumentEntity, index: Int, title: String, body: String) =
        viewModelScope.launch {
            val slides = SlidesCodec.parse(doc.content)
            if (index in slides.indices) {
                slides[index] = slides[index].copy(title = title, body = body)
                repository.updateContent(doc.id, SlidesCodec.write(slides))
            }
        }

    fun deleteSlide(doc: DocumentEntity, index: Int) = viewModelScope.launch {
        val slides = SlidesCodec.parse(doc.content)
        if (slides.size > 1 && index in slides.indices) {
            slides.removeAt(index)
            repository.updateContent(doc.id, SlidesCodec.write(slides))
        }
    }

    class Factory(private val repository: DocumentRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DocumentsViewModel(repository) as T
    }
}
