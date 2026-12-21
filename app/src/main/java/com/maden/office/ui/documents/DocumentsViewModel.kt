package com.maden.office.ui.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.maden.office.data.DocumentEntity
import com.maden.office.data.DocumentRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DocumentsViewModel(private val repository: DocumentRepository) : ViewModel() {

    val documents: StateFlow<List<DocumentEntity>> =
        repository.documents.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addSampleDocument() {
        viewModelScope.launch {
            repository.addSample("Dokumen ${documents.value.size + 1}", "DOCX")
        }
    }

    class Factory(private val repository: DocumentRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DocumentsViewModel(repository) as T
    }
}
