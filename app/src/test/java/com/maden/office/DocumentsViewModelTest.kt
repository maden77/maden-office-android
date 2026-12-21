package com.maden.office

import com.maden.office.data.DocumentDao
import com.maden.office.data.DocumentEntity
import com.maden.office.data.DocumentRepository
import com.maden.office.ui.documents.DocumentsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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

        override suspend fun insert(document: DocumentEntity) {
            items.value = items.value + document
        }
    }

    @Test
    fun addSampleDocument_appendsToList() = runTest {
        val viewModel = DocumentsViewModel(DocumentRepository(FakeDocumentDao()))

        viewModel.addSampleDocument()

        val result = viewModel.documents.first()
        assertEquals(1, result.size)
    }
}
