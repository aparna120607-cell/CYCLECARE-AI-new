package com.example

import android.app.Application
import com.example.data.database.CycleCareDatabase
import com.example.data.preferences.CycleCarePreferencesDataStore
import com.example.data.repository.CycleCareRepository
import com.example.notifications.NotificationHelper
import com.example.security.KeystoreCryptoManager

class CycleCareApplication : Application() {
    val database: CycleCareDatabase by lazy { CycleCareDatabase.getInstance(this) }
    val cryptoManager: KeystoreCryptoManager by lazy { KeystoreCryptoManager() }
    val repository: CycleCareRepository by lazy {
        CycleCareRepository(database, cryptoManager)
    }
    val preferencesDataStore: CycleCarePreferencesDataStore by lazy {
        CycleCarePreferencesDataStore(this)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
    }
}
