package com.tawakkul.core.alarms

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.core.app.AlarmManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.tawakkul.core.model.Prayer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

interface AlarmSink {
    val exactAllowed: Flow<Boolean>

    fun replaceAll(alarms: List<PrayerAlarm>)
}

internal class SystemAlarmSink @Inject constructor(@ApplicationContext private val context: Context) : AlarmSink {
    private val manager = checkNotNull(context.getSystemService<AlarmManager>())

    override val exactAllowed: Flow<Boolean> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(canBeExact())
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val changes = IntentFilter(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
            ContextCompat.registerReceiver(context, receiver, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        trySend(canBeExact())
        awaitClose { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.unregisterReceiver(receiver) }
    }.conflate().distinctUntilChanged()

    override fun replaceAll(alarms: List<PrayerAlarm>) {
        val wanted = alarms.associateBy { it.kind to it.prayer }
        AlarmKind.entries.forEach { kind ->
            Prayer.entries.forEach { prayer ->
                val alarm = wanted[kind to prayer]
                if (alarm == null) cancel(kind, prayer) else set(alarm)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun set(alarm: PrayerAlarm) {
        val intent = AlarmReceiver.intent(context, alarm.kind, alarm.prayer).putAlarm(alarm)
        val pending = checkNotNull(pending(intent, PendingIntent.FLAG_UPDATE_CURRENT))
        val at = alarm.at.toEpochMilli()
        if (canBeExact()) {
            AlarmManagerCompat.setExactAndAllowWhileIdle(manager, AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            AlarmManagerCompat.setAndAllowWhileIdle(manager, AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    private fun cancel(kind: AlarmKind, prayer: Prayer) {
        pending(AlarmReceiver.intent(context, kind, prayer), PendingIntent.FLAG_NO_CREATE)?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    private fun pending(intent: Intent, flag: Int): PendingIntent? =
        PendingIntent.getBroadcast(context, 0, intent, flag or PendingIntent.FLAG_IMMUTABLE)

    private fun canBeExact() = AlarmManagerCompat.canScheduleExactAlarms(manager)
}

internal fun Intent.putAlarm(alarm: PrayerAlarm): Intent = putExtra(KIND, alarm.kind.name)
    .putExtra(PRAYER, alarm.prayer.name)
    .putExtra(JUMUAH, alarm.isJumuah)
    .putExtra(AT, alarm.at.toEpochMilli())
    .putExtra(PRAYER_TIME, alarm.prayerTime.toEpochMilli())

internal fun Intent.alarm(): PrayerAlarm? {
    val kind = AlarmKind.entries.find { it.name == getStringExtra(KIND) }
    val prayer = Prayer.entries.find { it.name == getStringExtra(PRAYER) }
    return if (kind == null || prayer == null) {
        null
    } else {
        PrayerAlarm(
            kind = kind,
            prayer = prayer,
            isJumuah = getBooleanExtra(JUMUAH, false),
            at = Instant.ofEpochMilli(getLongExtra(AT, 0)),
            prayerTime = Instant.ofEpochMilli(getLongExtra(PRAYER_TIME, 0)),
        )
    }
}

private const val KIND = "kind"
private const val PRAYER = "prayer"
private const val JUMUAH = "jumuah"
private const val AT = "at"
private const val PRAYER_TIME = "prayer_time"
