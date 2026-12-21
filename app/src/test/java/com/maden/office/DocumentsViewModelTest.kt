package com.maden.office

import com.maden.office.data.DocumentDao
import com.maden.office.data.DocumentEntity
import com.maden.office.data.DocumentRepository
import com.maden.office.ui.documents.DocumentsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DocumentsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeDocumentDao : DocumentDao {
        private val items = MutableStateFlow<List<DocumentEntity>>(emptyList())

        override fun observeAll(): Flow<List<DocumentEntity>> = items

        override suspend fun insert(document: DocumentEntity): Long {
            items.value = items.value + document
            return 0L
        }

        override suspend fun updateContent(id: Long, content: String, updatedAt: Long) {
            items.value = items.value.map {
                if (it.id == id) it.copy(content = content, updatedAt = updatedAt) else it
            }
        }

        override suspend fun delete(document: DocumentEntity) {
            items.value = items.value - document
        }
    }

    @Test
    fun addDocument_appendsToList() = runTest {
        val viewModel = DocumentsViewModel(DocumentRepository(FakeDocumentDao()))

        viewModel.addDocument("Laporan", "DOCX")

        assertEquals(1, viewModel.uiState.value.items.size)
    }

    @Test
    fun search_filtersByTitleOrContent() = runTest {
        val viewModel = DocumentsViewModel(DocumentRepository(FakeDocumentDao()))

        viewModel.addDocument("Laporan penjualan", "DOCX")
        viewModel.addDocument("Catatan harian", "PDF")
        viewModel.setQuery("lap")

        assertEquals(1, viewModel.filteredItems.value.size)
    }

    @Test
    fun importDocument_addsContentAndSelectsIt() = runTest {
        val viewModel = DocumentsViewModel(DocumentRepository(FakeDocumentDao()))

        viewModel.importDocument("catatan", "isi rahasia", "TXT")

        assertEquals(1, viewModel.uiState.value.items.size)
        assertEquals("isi rahasia", viewModel.uiState.value.items.first().content)
    }
}
