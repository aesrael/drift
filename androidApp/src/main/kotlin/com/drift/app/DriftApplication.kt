package com.drift.app

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.drift.app.di.AppGraph
import com.drift.app.platform.androidPlatformDeps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DriftApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var rescan: Job? = null

    override fun onCreate() {
        super.onCreate()
        // Runs for every process start, including when Android Auto binds the playback service
        // before any Activity exists, so the service always has a fully built graph.
        AppGraph.init(androidPlatformDeps(this))
        // New downloads / synced files show up on their own: rescan (debounced) when MediaStore audio changes.
        contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                rescan?.cancel()
                rescan = scope.launch { delay(3_000); runCatching { AppGraph.refreshLibraryState(force = true) } }
            }
        })
    }
}
