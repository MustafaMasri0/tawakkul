package com.tawakkul.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

class BatterySaver @Inject constructor(@ApplicationContext private val context: Context) {
    val holdsBackTicks: Flow<Boolean> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flowOf(false) else isOn().distinctUntilChanged()

    private fun isOn(): Flow<Boolean> = callbackFlow {
        val power = checkNotNull(context.getSystemService<PowerManager>())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(power.isPowerSaveMode)
            }
        }
        val changes = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(power.isPowerSaveMode)
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate()
}
