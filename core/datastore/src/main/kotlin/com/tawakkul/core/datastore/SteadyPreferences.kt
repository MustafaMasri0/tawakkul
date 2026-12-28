package com.tawakkul.core.datastore

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen

internal class SteadyPreferences(
    private val dataStore: DataStore<Preferences>,
    private val name: String,
    private val fallback: Preferences? = null,
) {
    @Volatile
    private var lastRead: Preferences? = null

    val data: Flow<Preferences> = flow {
        var failuresInARow = 0
        var hasSent = false
        emitAll(
            dataStore.data
                .onEach {
                    lastRead = it
                    failuresInARow = 0
                    hasSent = true
                }
                .retryWhen { error, _ ->
                    if (error !is IOException) return@retryWhen false
                    failuresInARow++
                    Log.w(TAG, "Read $failuresInARow of $name failed", error)
                    val standIn = lastRead ?: fallback
                    if (failuresInARow == QUICK_TRIES && !hasSent && standIn != null) {
                        hasSent = true
                        emit(standIn)
                    }
                    delay(retryDelay(failuresInARow))
                    true
                },
        )
    }

    private fun retryDelay(failures: Int) =
        (FirstRetry * (1 shl (failures - 1).coerceAtMost(MAX_DOUBLINGS))).coerceAtMost(LongestRetry)

    private companion object {
        const val TAG = "SavedSettings"
        const val QUICK_TRIES = 3
        const val MAX_DOUBLINGS = 8
        val FirstRetry = 250.milliseconds
        val LongestRetry = 1.minutes
    }
}
