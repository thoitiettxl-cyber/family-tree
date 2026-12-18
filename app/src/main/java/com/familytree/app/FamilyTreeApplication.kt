package com.familytree.app

import android.app.Application
import com.familytree.app.data.AppDatabase
import com.familytree.app.data.FamilyRepository
import com.familytree.app.data.PhotoStore
import com.familytree.app.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FamilyTreeApplication : Application() {
    lateinit var database: AppDatabase
    lateinit var repository: FamilyRepository
    lateinit var settingsStore: SettingsStore
    lateinit var photoStore: PhotoStore
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        repository = FamilyRepository(database)
        settingsStore = SettingsStore(this)
        photoStore = PhotoStore(this)
        appScope.launch(Dispatchers.IO) { repository.refresh() }
    }
}
