package com.maden.office.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query(
        """
        SELECT * FROM documents
        WHERE trashedAt IS NULL AND (:folderId IS NULL OR folderId = :folderId)
        ORDER BY updatedAt DESC
        """
    )
    fun observeActive(folderId: Long?): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE favorite = 1 AND trashedAt IS NULL ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE trashedAt IS NOT NULL ORDER BY updatedAt DESC")
    fun observeTrashed(): Flow<List<DocumentEntity>>

    @Insert
    suspend fun insert(document: DocumentEntity): Long

    @Query("UPDATE documents SET content = :content, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateContent(id: Long, content: String, updatedAt: Long)

    @Query("UPDATE documents SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE documents SET favorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE documents SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun moveToFolder(id: Long, folderId: Long?, updatedAt: Long)

    @Query("UPDATE documents SET folderId = NULL, updatedAt = :updatedAt WHERE folderId = :folderId")
    suspend fun clearFolderDocuments(folderId: Long, updatedAt: Long)

    @Query("UPDATE documents SET trashedAt = :trashedAt WHERE id = :id")
    suspend fun setTrashedAt(id: Long, trashedAt: Long?)

    @Delete
    suspend fun delete(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun purgeById(id: Long)
}
