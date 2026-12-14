package com.example

import android.app.Application
import com.example.data.backup.BackupManager
import com.example.data.local.MyArchiveDatabase
import com.example.data.preferences.PreferencesManager
import com.example.data.repository.ArchiveRepository
import com.example.data.storage.AttachmentStorageManager

class MyArchiveApp : Application() {
    lateinit var database: MyArchiveDatabase
        private set
    lateinit var storageManager: AttachmentStorageManager
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var backupManager: BackupManager
        private set
    lateinit var repository: ArchiveRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = MyArchiveDatabase.create(this)
        storageManager = AttachmentStorageManager(this)
        preferencesManager = PreferencesManager(this)
        backupManager = BackupManager(this, database, storageManager, preferencesManager)
        repository = ArchiveRepository(database, storageManager)
    }
}
