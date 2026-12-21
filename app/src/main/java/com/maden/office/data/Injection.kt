package com.maden.office.data

import android.content.Context

object Injection {
    lateinit var repository: DocumentRepository
        private set

    fun init(context: Context) {
        if (::repository.isInitialized) return
        val dao = AppDatabase.get(context.applicationContext).documentDao()
        repository = DocumentRepository(dao)
    }
}
