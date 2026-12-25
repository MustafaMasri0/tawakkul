package com.tawakkul.core.alarms.silence

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.AlarmManagerCompat
import androidx.core.content.getSystemService
import com.tawakkul.core.alarms.SilenceReceiver
import com.tawakkul.core.alarms.setWaking
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

interface SilenceAlarm {
    fun set(at: Instant?)
}

internal class SystemSilenceAlarm @Inject constructor(@ApplicationContext private val context: Context) :
    SilenceAlarm {
    private val manager = checkNotNull(context.getSystemService<AlarmManager>())

    override fun set(at: Instant?) {
        val change = pending(SilenceReceiver.ACTION_CHANGE)
        val check = pending(SilenceReceiver.ACTION_CHECK)
        if (at == null) {
            manager.cancel(change)
            manager.cancel(check)
        } else {
            manager.setWaking(at, change)
            val later = (at + PermissionLossCheck).toEpochMilli()
            AlarmManagerCompat.setAndAllowWhileIdle(manager, AlarmManager.RTC_WAKEUP, later, check)
        }
    }

    private fun pending(action: String): PendingIntent =
        PendingIntent.getBroadcast(context, 0, SilenceReceiver.intent(context, action), PendingIntent.FLAG_IMMUTABLE)

    private companion object {
        val PermissionLossCheck: Duration = Duration.ofMinutes(1)
    }
}
