package com.maden.office.data

import kotlinx.coroutines.flow.Flow

class DocumentRepository(private val dao: DocumentDao) {

    val documents: Flow<List<DocumentEntity>> = dao.observeAll()

    suspend fun add(title: String, kind: String): Long =
        dao.insert(
            DocumentEntity(
                title = title,
                kind = kind,
                updatedAt = System.currentTimeMillis()
            )
        )

    suspend fun updateContent(id: Long, content: String) =
        dao.updateContent(id, content, System.currentTimeMillis())

    suspend fun delete(document: DocumentEntity) =
        dao.delete(document)
}
