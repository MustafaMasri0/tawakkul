package com.tawakkul.core.alarms.ticks

import android.annotation.SuppressLint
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

    data class Exact(override val at: Instant) : Tick

    data class Late(override val at: Instant) : Tick
}

interface TickAlarm {
    fun set(tick: Tick?)
}

internal class SystemTickAlarm @Inject constructor(@ApplicationContext private val context: Context) : TickAlarm {
    private val manager = checkNotNull(context.getSystemService<AlarmManager>())

    override fun set(tick: Tick?) {
        val exact = pending(TickReceiver.ACTION_TICK)
        val fallback = pending(TickReceiver.ACTION_LATE_TICK)
        when (tick) {
            null -> {
                manager.cancel(exact)
                manager.cancel(fallback)
            }

            is Tick.Exact -> {
                try {
                    setExact(tick.at, exact)
                } catch (_: SecurityException) {
                    manager.cancel(exact)
                }
                manager.set(AlarmManager.RTC, (tick.at + PermissionLossCheck).toEpochMilli(), fallback)
            }

            is Tick.Late -> {
                manager.cancel(exact)
                manager.set(AlarmManager.RTC, tick.at.toEpochMilli(), fallback)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun setExact(at: Instant, tick: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC, at.toEpochMilli(), tick)
        } else {
            manager.setExact(AlarmManager.RTC, at.toEpochMilli(), tick)
        }
    }

    private fun pending(action: String): PendingIntent =
        PendingIntent.getBroadcast(context, 0, TickReceiver.intent(context, action), PendingIntent.FLAG_IMMUTABLE)

    private companion object {
        val PermissionLossCheck: Duration = Duration.ofMinutes(15)
    }
}
