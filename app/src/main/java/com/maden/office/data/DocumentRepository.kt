package com.maden.office.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

class DocumentRepository(
    private val documentDao: DocumentDao,
    private val folderDao: FolderDao
) {
    fun activeRoot(): Flow<List<DocumentEntity>> = documentDao.observeActive(null)
    fun activeDocuments(folderId: Flow<Long?>): Flow<List<DocumentEntity>> =
        folderId.flatMapLatest { id -> documentDao.observeActive(id) }
    val favorites: Flow<List<DocumentEntity>> = documentDao.observeFavorites()
    val trashed: Flow<List<DocumentEntity>> = documentDao.observeTrashed()
    val folders: Flow<List<FolderEntity>> = folderDao.observeAll()

    private fun now() = System.currentTimeMillis()

    suspend fun add(title: String, kind: String, folderId: Long? = null): Long =
        documentDao.insert(
            DocumentEntity(
                title = title,
                kind = kind,
                folderId = folderId,
                updatedAt = now()
            )
        )

    suspend fun duplicate(source: DocumentEntity): Long =
        documentDao.insert(
            source.copy(
                id = 0,
                title = "${source.title} - salinan",
                favorite = false,
                trashedAt = null,
                createdAt = now(),
                updatedAt = now()
            )
        )

    suspend fun updateContent(id: Long, content: String) =
        documentDao.updateContent(id, content, now())

    suspend fun rename(id: Long, title: String) =
        documentDao.rename(id, title, now())

    suspend fun setFavorite(id: Long, favorite: Boolean) =
        documentDao.setFavorite(id, favorite, now())

    suspend fun moveToFolder(id: Long, folderId: Long?) =
        documentDao.moveToFolder(id, folderId, now())

    suspend fun trash(document: DocumentEntity) =
        documentDao.setTrashedAt(document.id, now())

    suspend fun restore(document: DocumentEntity) =
        documentDao.setTrashedAt(document.id, null)

    suspend fun purge(document: DocumentEntity) =
        documentDao.delete(document)

    suspend fun purgeById(id: Long) = documentDao.purgeById(id)

    suspend fun addFolder(name: String): Long =
        folderDao.insert(FolderEntity(name = name.trim()))

    suspend fun deleteFolder(folder: FolderEntity) {
        documentDao.clearFolderDocuments(folder.id, now())
        folderDao.delete(folder)
    }
}
