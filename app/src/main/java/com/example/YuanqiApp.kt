package com.example

import android.app.Application
import com.example.data.local.PhotoStorageHelper
import com.example.data.local.YuanqiDatabase
import com.example.data.repository.JournalRepository

class AppContainer(application: Application) {
    private val database: YuanqiDatabase = YuanqiDatabase.getInstance(application)
    val photoStorage: PhotoStorageHelper = PhotoStorageHelper(application)
    val journalRepository: JournalRepository = JournalRepository(
        checkInDao = database.checkInDao(),
        dailyPlanDao = database.dailyPlanDao(),
        photoStorage = photoStorage,
    )
}

class YuanqiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
