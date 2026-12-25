package com.tawakkul.core.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tawakkul.core.alarms.di.AlarmScope
import com.tawakkul.core.model.Prayer
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {
    @Inject
    lateinit var alarms: PrayerAlarms

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val alarm = intent.alarm() ?: return
        finishLater(scope) { alarms.onAlarm(alarm) }
    }

    companion object {
        internal fun intent(context: Context, kind: AlarmKind, prayer: Prayer): Intent =
            Intent(context, AlarmReceiver::class.java).setAction("${kind.name}.${prayer.name}")
    }
}

@AndroidEntryPoint
class PhoneChangesReceiver : BroadcastReceiver() {
    @Inject
    lateinit var alarms: PrayerAlarms

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        finishLater(scope) {
            if (intent.action == Intent.ACTION_TIMEZONE_CHANGED) alarms.onTimeZoneChanged() else alarms.schedule()
        }
    }
}

private fun BroadcastReceiver.finishLater(scope: CoroutineScope, work: suspend () -> Unit) {
    val result = goAsync()
    scope.launch {
        try {
            work()
        } finally {
            result?.finish()
        }
    }
}
