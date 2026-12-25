package fr.chatondearu.nmcc

import android.app.Application
import fr.chatondearu.nmcc.store.LocalRuleStore
import fr.chatondearu.nmcc.store.OfflineBootstrap
import fr.chatondearu.nmcc.network.ApiClient
import fr.chatondearu.nmcc.prefs.AppPrefs
import fr.chatondearu.nmcc.sync.EventReporter
import fr.chatondearu.nmcc.sync.SyncCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File

class NmccApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var prefs: AppPrefs
        private set
    lateinit var api: ApiClient
        private set
    lateinit var store: LocalRuleStore
        private set
    lateinit var sync: SyncCoordinator
        private set
    lateinit var events: EventReporter
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = AppPrefs(this)
        // Network calls never run on the main thread: blocking the calling one is safe.
        api = ApiClient(File(noBackupFilesDir, "session_cookies.json")) {
            runBlocking { prefs.clearSessionLocal() }
        }
        store = LocalRuleStore(prefs)
        sync = SyncCoordinator(api, prefs, store)
        events = EventReporter(api, prefs, appScope)
        appScope.launch {
            // Any read moves caller numbers out of the backed-up preferences, without waiting for a call.
            prefs.getEventQueueJson()
            OfflineBootstrap.ensureBundledList(this@NmccApp, prefs)
        }
    }

    companion object {
        lateinit var instance: NmccApp
            private set
    }
}
