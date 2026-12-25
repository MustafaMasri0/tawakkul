package com.tawakkul.core.audio.download

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

internal fun interface DownloadScheduler {
    fun schedule(needsWifi: Boolean)
}

internal class WorkDownloadScheduler @Inject constructor(@ApplicationContext private val context: Context) :
    DownloadScheduler {
    override fun schedule(needsWifi: Boolean) {
        val network = if (needsWifi) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setConstraints(Constraints(requiredNetworkType = network))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, request)
    }

    internal companion object {
        const val NAME = "recitation-downloads"
        private const val BACKOFF_SECONDS = 30L
    }
}
