package com.tawakkul.core.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject

internal class IqamaWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val file = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java).iqamaFile()
        return when {
            file.refresh() -> Result.success()
            runAttemptCount < MAX_RETRIES -> Result.retry()
            else -> Result.failure()
        }
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun iqamaFile(): IqamaFile
    }

    private companion object {
        const val MAX_RETRIES = 5
    }
}

class IqamaUpdates @Inject constructor(@param:ApplicationContext private val context: Context) {
    fun keepFresh() {
        val weekly = PeriodicWorkRequestBuilder<IqamaWorker>(DAYS, TimeUnit.DAYS)
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, weekly)
    }

    internal companion object {
        const val NAME = "iqama-times"
        const val DAYS = 7L
    }
}
