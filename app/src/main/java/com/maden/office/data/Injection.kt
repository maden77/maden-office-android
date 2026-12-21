package com.maden.office.data

import android.content.Context

object Injection {
    lateinit var repository: DocumentRepository
        private set

    fun init(context: Context) {
        if (::repository.isInitialized) return
        val db = AppDatabase.get(context.applicationContext)
        repository = DocumentRepository(db.documentDao(), db.folderDao())
    }
}
