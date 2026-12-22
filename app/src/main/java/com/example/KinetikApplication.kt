package com.example

import android.app.Application
import com.example.data.download.OfflineDownloadManager
import com.example.data.local.KinetikDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.MediaRepository
import com.example.player.KinetikPlayerController

class AppContainer(application: Application) {
    private val database = KinetikDatabase.getInstance(application)
    private val dao = database.kinetikDao()
    val settingsStore = SettingsDataStore(application)
    val downloadManager = OfflineDownloadManager(application, dao)
    val repository = MediaRepository(application, dao, downloadManager, settingsStore)
    val playerController = KinetikPlayerController(application, repository)
}

class KinetikApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
