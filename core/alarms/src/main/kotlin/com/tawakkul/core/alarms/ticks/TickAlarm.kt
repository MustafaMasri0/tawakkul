package com.tawakkul.core.alarms.ticks

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService
import com.tawakkul.core.alarms.TickReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

sealed interface Tick {
    val at: Instant

    data class Exact(override val at: Instant, val turn: Instant) : Tick

    data class Late(override val at: Instant) : Tick
}

interface TickAlarm {
    fun set(tick: Tick?)
}

internal class SystemTickAlarm @Inject constructor(@ApplicationContext private val context: Context) : TickAlarm {
    private val manager = checkNotNull(context.getSystemService<AlarmManager>())

    override fun set(tick: Tick?) {
        val exact = pending(TickReceiver.ACTION_TICK)
        val late = pending(TickReceiver.ACTION_LATE_TICK)
        val idle = pending(TickReceiver.ACTION_IDLE_TICK)
        when (tick) {
            null -> {
                manager.cancel(exact)
                manager.cancel(late)
                manager.cancel(idle)
            }

            is Tick.Exact -> {
                setExact(tick.at, exact)
                manager.cancel(late)
                setThroughBatterySaver(minOf(tick.turn, tick.at + MissedTicksCheck), idle)
            }

            is Tick.Late -> {
                manager.cancel(exact)
                setSoonAfter(tick.at, late)
                setThroughBatterySaver(tick.at, idle)
            }
        }
    }

    private fun setExact(at: Instant, tick: PendingIntent) = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC, at.toEpochMilli(), tick)
        } else {
            manager.setExact(AlarmManager.RTC, at.toEpochMilli(), tick)
        }
    } catch (_: SecurityException) {
        manager.cancel(tick)
    }

    private fun setSoonAfter(at: Instant, tick: PendingIntent) =
        manager.setWindow(AlarmManager.RTC, at.toEpochMilli(), Window.toMillis(), tick)

    private fun setThroughBatterySaver(at: Instant, tick: PendingIntent) =
        manager.setAndAllowWhileIdle(AlarmManager.RTC, at.toEpochMilli(), tick)

    private fun pending(action: String): PendingIntent =
        PendingIntent.getBroadcast(context, 0, TickReceiver.intent(context, action), PendingIntent.FLAG_IMMUTABLE)

    private companion object {
        val Window: Duration = Duration.ofMinutes(10)
        val MissedTicksCheck: Duration = Duration.ofMinutes(15)
    }
}
