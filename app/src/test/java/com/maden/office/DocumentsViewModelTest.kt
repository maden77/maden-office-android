package com.maden.office

import com.maden.office.data.DocumentDao
import com.maden.office.data.DocumentEntity
import com.maden.office.data.DocumentRepository
import com.maden.office.data.FolderDao
import com.maden.office.data.FolderEntity
import com.maden.office.ui.documents.DocumentsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DocumentsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeDocumentDao : DocumentDao {
        val items = MutableStateFlow<List<DocumentEntity>>(emptyList())

        override fun observeActive(folderId: Long?): Flow<List<DocumentEntity>> = items

        override fun observeFavorites(): Flow<List<DocumentEntity>> = MutableStateFlow(emptyList())

        override fun observeTrashed(): Flow<List<DocumentEntity>> = MutableStateFlow(emptyList())

        override suspend fun insert(document: DocumentEntity): Long {
            items.value = items.value + document.copy(id = items.value.size.toLong() + 1)
            return items.value.last().id
        }

        override suspend fun updateContent(id: Long, content: String, updatedAt: Long) {
            items.value = items.value.map {
                if (it.id == id) it.copy(content = content, updatedAt = updatedAt) else it
            }
        }

        override suspend fun rename(id: Long, title: String, updatedAt: Long) {
            items.value = items.value.map { if (it.id == id) it.copy(title = title) else it }
        }

        override suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long) {
            items.value = items.value.map { if (it.id == id) it.copy(favorite = favorite) else it }
        }

        override suspend fun moveToFolder(id: Long, folderId: Long?, updatedAt: Long) {
            items.value = items.value.map { if (it.id == id) it.copy(folderId = folderId) else it }
        }

        override suspend fun clearFolderDocuments(folderId: Long, updatedAt: Long) {
            items.value = items.value.map {
                if (it.folderId == folderId) it.copy(folderId = null, updatedAt = updatedAt) else it
            }
        }

        override suspend fun setTrashedAt(id: Long, trashedAt: Long?) {
            items.value = items.value.map { if (it.id == id) it.copy(trashedAt = trashedAt) else it }
        }

        override suspend fun delete(document: DocumentEntity) {
            items.value = items.value - document
        }

        override suspend fun purgeById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
    }

    private class FakeFolderDao : FolderDao {
        override fun observeAll(): Flow<List<FolderEntity>> = MutableStateFlow(emptyList())
        override suspend fun insert(folder: FolderEntity): Long = 1L
        override suspend fun delete(folder: FolderEntity) = Unit
    }

    private fun viewModel(dao: DocumentDao = FakeDocumentDao()) =
        DocumentsViewModel(DocumentRepository(dao, FakeFolderDao()))

    @Test
    fun addDocument_appendsToList() = runTest {
        val vm = viewModel()
        vm.addDocument("Laporan", "DOCX")
        assertEquals(1, vm.uiState.value.items.size)
    }

    @Test
    fun openFolder_setsActiveFolder() = runTest {
        val vm = viewModel()
        vm.openFolder(7L)
        assertEquals(7L, vm.uiState.value.currentFolderId)
        vm.closeFolder()
        assertEquals(null, vm.uiState.value.currentFolderId)
    }

    @Test
    fun search_filtersByTitleOrContent() = runTest {
        val vm = viewModel()
        vm.addDocument("Laporan penjualan", "DOCX")
        vm.addDocument("Catatan harian", "PDF")
        vm.setQuery("lap")
        assertEquals(1, vm.filteredItems.value.size)
    }

    @Test
    fun importDocument_addsContentAndSelectsIt() = runTest {
        val vm = viewModel()
        vm.importDocument("catatan", "isi rahasia", "TXT")
        assertEquals(1, vm.uiState.value.items.size)
        assertEquals("isi rahasia", vm.uiState.value.items.first().content)
    }

    @Test
    fun toggleFavorite_marksDocument() = runTest {
        val dao = FakeDocumentDao()
        val vm = viewModel(dao)
        vm.addDocument("Favorit saya", "DOCX")
        val doc = dao.items.value.first()
        vm.toggleFavorite(doc)
        assertTrue(dao.items.value.first().favorite)
    }

    @Test
    fun delete_trashesDocument() = runTest {
        val dao = FakeDocumentDao()
        val vm = viewModel(dao)
        vm.addDocument("Akan dihapus", "PDF")
        vm.delete(dao.items.value.first())
        assertFalse(dao.items.value.first().trashedAt == null)
    }
}
