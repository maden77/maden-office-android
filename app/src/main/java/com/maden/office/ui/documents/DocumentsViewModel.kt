package com.maden.office.ui.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.maden.office.data.DocumentEntity
import com.maden.office.data.DocumentRepository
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

    class Factory(private val repository: DocumentRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DocumentsViewModel(repository) as T
    }
}
