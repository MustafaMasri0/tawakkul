package com.tawakkul.core.alarms.adhan

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject

internal fun interface AdhanDownloadScheduler {
    fun schedule(needsWifi: Boolean, restart: Boolean)
}

internal class WorkAdhanDownloadScheduler @Inject constructor(@ApplicationContext private val context: Context) :
    AdhanDownloadScheduler {
    override fun schedule(needsWifi: Boolean, restart: Boolean) {
        val network = if (needsWifi) NetworkType.UNMETERED else NetworkType.CONNECTED
        val policy = if (restart) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
        val request = OneTimeWorkRequestBuilder<AdhanDownloadWorker>()
            .setConstraints(Constraints(requiredNetworkType = network))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(NAME, policy, request)
    }

    private companion object {
        const val NAME = "adhan-downloads"
        const val BACKOFF_SECONDS = 30L
    }
}

internal class AdhanDownloadWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val dependencies = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        return if (dependencies.adhanDownloads().run()) Result.success() else Result.retry()
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun adhanDownloads(): StoredAdhanDownloads
    }
}
