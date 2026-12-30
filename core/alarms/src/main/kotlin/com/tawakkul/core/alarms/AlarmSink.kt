package com.tawakkul.core.alarms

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
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.Prayer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

interface AlarmSink {
    val exactAllowed: Flow<Boolean>

    fun replaceAll(next: List<PrayerAlarm>, stillDue: List<PrayerAlarm> = emptyList())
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

    override fun replaceAll(next: List<PrayerAlarm>, stillDue: List<PrayerAlarm>) {
        val wanted = next.associateBy { it.slot }
        val kept = stillDue.mapTo(mutableSetOf()) { it.slot }
        Slot.All.forEach { slot ->
            val alarm = wanted[slot]
            if (alarm != null) {
                set(alarm)
            } else if (slot !in kept) {
                cancel(slot)
            }
        }
    }

    private fun set(alarm: PrayerAlarm) {
        val intent = AlarmReceiver.intent(context, alarm.slot).putAlarm(alarm)
        manager.setWaking(alarm.at, checkNotNull(pending(intent, PendingIntent.FLAG_UPDATE_CURRENT)))
    }

    private fun cancel(slot: Slot) {
        pending(AlarmReceiver.intent(context, slot), PendingIntent.FLAG_NO_CREATE)?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    private fun pending(intent: Intent, flag: Int): PendingIntent? =
        PendingIntent.getBroadcast(context, 0, intent, flag or PendingIntent.FLAG_IMMUTABLE)

    private fun canBeExact() = AlarmManagerCompat.canScheduleExactAlarms(manager)
}

internal fun AlarmManager.setWaking(at: Instant, pending: PendingIntent) {
    if (AlarmManagerCompat.canScheduleExactAlarms(this)) {
        AlarmManagerCompat.setExactAndAllowWhileIdle(this, AlarmManager.RTC_WAKEUP, at.toEpochMilli(), pending)
    } else {
        AlarmManagerCompat.setAndAllowWhileIdle(this, AlarmManager.RTC_WAKEUP, at.toEpochMilli(), pending)
    }
}

internal data class Slot(val kind: AlarmKind, val prayer: Prayer, val onEvenDay: Boolean) {
    val name: String get() = "${kind.name}.${prayer.name}.${if (onEvenDay) "even" else "odd"}"

    companion object {
        val All = AlarmKind.entries.flatMap { kind ->
            kind.prayers.flatMap { prayer -> listOf(Slot(kind, prayer, true), Slot(kind, prayer, false)) }
        }
    }
}

private val PrayerAlarm.slot get() = Slot(kind, prayer, onEvenDay = date.toEpochDay() % 2 == 0L)

internal fun Intent.putAlarm(alarm: PrayerAlarm): Intent = putExtra(KIND, alarm.kind.name)
    .putExtra(PRAYER, alarm.prayer.name)
    .putExtra(DATE, alarm.date.toEpochDay())
    .putExtra(AT, alarm.at.toEpochMilli())
    .putExtra(PRAYER_TIME, alarm.prayerTime.toEpochMilli())
    .putExtra(REMINDERS, alarm.reminders.map { it.name }.toTypedArray())

internal fun Intent.alarm(): PrayerAlarm? {
    val kind = AlarmKind.entries.find { it.name == getStringExtra(KIND) }
    val prayer = Prayer.entries.find { it.name == getStringExtra(PRAYER) }
    return if (kind == null || prayer == null) {
        null
    } else {
        PrayerAlarm(
            kind = kind,
            prayer = prayer,
            date = LocalDate.ofEpochDay(getLongExtra(DATE, 0)),
            at = Instant.ofEpochMilli(getLongExtra(AT, 0)),
            prayerTime = Instant.ofEpochMilli(getLongExtra(PRAYER_TIME, 0)),
            reminders = getStringArrayExtra(REMINDERS).orEmpty()
                .mapNotNullTo(mutableSetOf()) { name -> AdhkarReminder.entries.find { it.name == name } },
        )
    }
}

private const val KIND = "kind"
private const val PRAYER = "prayer"
private const val DATE = "date"
private const val AT = "at"
private const val PRAYER_TIME = "prayer_time"
private const val REMINDERS = "reminders"
