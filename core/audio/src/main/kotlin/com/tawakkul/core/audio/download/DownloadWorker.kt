package com.tawakkul.core.audio.download

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class DownloadWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = coroutineScope {
        val dependencies = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        val showing = launch { show(dependencies) }
        val succeeded = dependencies.downloads().run()
        showing.cancel()
        if (succeeded) Result.success() else Result.retry()
    }

    private suspend fun show(dependencies: Dependencies) {
        val notification = dependencies.notification()
        try {
            dependencies.downloads().downloads
                .map { it.active?.run { key to (value.fraction * PERCENT).toInt() } }
                .filterNotNull()
                .distinctUntilChanged()
                .conflate()
                .collect { (surah, percent) ->
                    setForeground(notification.of(surah, percent))
                    delay(UPDATE_MILLIS)
                }
        } catch (error: IllegalStateException) {
            Log.w(TAG, "Downloading without a notification", error)
        }
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun downloads(): StoredRecitationDownloads

        fun notification(): DownloadNotification
    }

    private companion object {
        const val TAG = "DownloadWorker"
        const val PERCENT = 100
        const val UPDATE_MILLIS = 1_000L
    }
}
