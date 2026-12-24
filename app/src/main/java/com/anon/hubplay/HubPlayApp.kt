package com.anon.hubplay

import android.app.Application
import com.anon.hubplay.data.AppDatabase
import com.anon.hubplay.data.Prefs
import com.anon.hubplay.library.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HubPlayApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.build(this) }
    val prefs: Prefs by lazy { Prefs(this) }
    val repository: LibraryRepository by lazy { LibraryRepository(this, database, prefs) }

    override fun onCreate() {
        super.onCreate()
        appScope.launch { repository.ensureShortcutsSeeded() }
    }
}
