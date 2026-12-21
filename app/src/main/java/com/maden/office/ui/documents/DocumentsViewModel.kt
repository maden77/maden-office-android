package com.maden.office.ui.documents

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.maden.office.data.DocumentEntity
import com.maden.office.data.DocumentRepository
import com.maden.office.data.FolderEntity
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
    val favorites: List<DocumentEntity> = emptyList(),
    val trashed: List<DocumentEntity> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val currentFolderId: Long? = null,
    val selectedId: Long? = null,
    val showAddDialog: Boolean = false,
    val showFolderDialog: Boolean = false
)

class DocumentsViewModel(private val repository: DocumentRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(DocUiState())
    val uiState: StateFlow<DocUiState> = _uiState.asStateFlow()

    private val _currentFolderId = MutableStateFlow<Long?>(null)
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val filteredItems: StateFlow<List<DocumentEntity>> =
        combine(_uiState, _query) { state, q ->
            if (q.isBlank()) state.items
            else state.items.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.content.contains(q, ignoreCase = true)
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            repository.activeDocuments(_currentFolderId).collect { list ->
                _uiState.update { it.copy(items = list) }
            }
        }
        viewModelScope.launch {
            repository.favorites.collect { f -> _uiState.update { it.copy(favorites = f) } }
        }
        viewModelScope.launch {
            repository.trashed.collect { t -> _uiState.update { it.copy(trashed = t) } }
        }
        viewModelScope.launch {
            repository.folders.collect { f -> _uiState.update { it.copy(folders = f) } }
        }
    }

    fun setQuery(value: String) { _query.value = value }

    fun openAddDialog(show: Boolean) = _uiState.update { it.copy(showAddDialog = show) }
    fun openFolderDialog(show: Boolean) = _uiState.update { it.copy(showFolderDialog = show) }

    fun addDocument(title: String, kind: String) = viewModelScope.launch {
        repository.add(title.ifBlank { "Tanpa Judul" }, kind, _uiState.value.currentFolderId)
        _uiState.update { it.copy(showAddDialog = false) }
    }

    fun importDocument(title: String, content: String, kind: String) = viewModelScope.launch {
        val id = repository.add(title.ifBlank { "Tanpa Judul" }, kind, _uiState.value.currentFolderId)
        repository.updateContent(id, content)
        _uiState.update { it.copy(showAddDialog = false, selectedId = id) }
    }

    fun open(id: Long) = _uiState.update { it.copy(selectedId = id) }
    fun back() = _uiState.update { it.copy(selectedId = null) }

    fun updateContent(id: Long, content: String) = viewModelScope.launch {
        repository.updateContent(id, content)
    }

    fun delete(document: DocumentEntity) = viewModelScope.launch {
        repository.trash(document)
        _uiState.update { it.copy(selectedId = null) }
    }

    // ----- Organisasi: folder, favorit, sampah, rename, duplikat -----

    fun openFolder(folderId: Long?) {
        _currentFolderId.value = folderId
        _uiState.update { it.copy(currentFolderId = folderId) }
    }

    fun closeFolder() = openFolder(null)

    fun createFolder(name: String) = viewModelScope.launch {
        repository.addFolder(name)
        _uiState.update { it.copy(showFolderDialog = false) }
    }

    fun deleteFolder(folder: FolderEntity) = viewModelScope.launch {
        repository.deleteFolder(folder)
        if (_uiState.value.currentFolderId == folder.id) closeFolder()
    }

    fun toggleFavorite(document: DocumentEntity) = viewModelScope.launch {
        repository.setFavorite(document.id, !document.favorite)
    }

    fun duplicate(document: DocumentEntity) = viewModelScope.launch {
        repository.duplicate(document)
    }

    fun rename(document: DocumentEntity, title: String) = viewModelScope.launch {
        repository.rename(document.id, title.ifBlank { document.title })
    }

    fun moveToFolder(document: DocumentEntity, folderId: Long?) = viewModelScope.launch {
        repository.moveToFolder(document.id, folderId)
    }

    fun restore(document: DocumentEntity) = viewModelScope.launch {
        repository.restore(document)
    }

    fun purge(document: DocumentEntity) = viewModelScope.launch {
        repository.purge(document)
    }

    // ----- Sheet CSV -----

    fun updateSheetCell(doc: DocumentEntity, row: Int, col: Int, value: String) = viewModelScope.launch {
        val rows = SheetCsv.parse(doc.content)
        if (row in rows.indices && col in rows[row].indices) {
            rows[row][col] = value
            repository.updateContent(doc.id, SheetCsv.write(rows))
        }
    }

    fun importSheet(title: String, csv: String) = viewModelScope.launch {
        val id = repository.add(title, "SHEET", _uiState.value.currentFolderId)
        repository.updateContent(
            id,
            csv.ifBlank { SheetCsv.write(List(SheetCsv.ROWS) { List(SheetCsv.COLS) { "" } }) }
        )
        _uiState.update { it.copy(showAddDialog = false, selectedId = id) }
    }

    // ----- Pembaca DOCX / XLSX ringan -----

    fun importOfficeText(kind: String, title: String, text: String) = viewModelScope.launch {
        val id = repository.add(title, kind, _uiState.value.currentFolderId)
        repository.updateContent(id, text)
        _uiState.update { it.copy(showAddDialog = false, selectedId = id) }
    }

    fun importPdf(context: Context, uri: Uri, title: String) = viewModelScope.launch {
        var id = 0L
        val result = runCatching {
            id = repository.add(title, "PDF", _uiState.value.currentFolderId)
            val dir = File(context.filesDir, "pdf")
            dir.mkdirs()
            val dest = File(dir, "$id.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output, bufferSize = 8192) }
            }
            require(dest.exists() && dest.length() > 0)
            dest.absolutePath
        }
        val path = result.getOrNull()
        if (path != null) {
            repository.updateContent(id, path)
            _uiState.update { it.copy(showAddDialog = false, selectedId = id) }
        } else if (id > 0) {
            repository.purgeById(id)
        }
    }

    // ----- Presentasi slide -----

    fun addSlide(doc: DocumentEntity) = viewModelScope.launch {
        val slides = SlidesCodec.parse(doc.content)
        slides.add(SlidesCodec.Slide("", ""))
        repository.updateContent(doc.id, SlidesCodec.write(slides))
    }

    fun updateSlide(doc: DocumentEntity, index: Int, title: String, body: String) = viewModelScope.launch {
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
