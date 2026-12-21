package com.maden.office.data

import kotlinx.coroutines.flow.Flow

class DocumentRepository(private val dao: DocumentDao) {

    val documents: Flow<List<DocumentEntity>> = dao.observeAll()

    suspend fun addSample(title: String, kind: String) {
        dao.insert(
            DocumentEntity(
                title = title,
                kind = kind,
                updatedAt = System.currentTimeMillis()
            )
        )
    }
}
