package com.tawakkul.core.alarms.notify

import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tawakkul.core.alarms.CountdownDismissedReceiver
import com.tawakkul.core.alarms.R
import com.tawakkul.core.alarms.countdown.CountdownDisplay
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.designsystem.component.formatClock
import com.tawakkul.core.designsystem.component.formatCountdown
import com.tawakkul.core.designsystem.component.prayerNameResource
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import javax.inject.Inject

internal class CountdownNotification @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notifications: PrayerNotifications,
) : CountdownDisplay {
    override fun show(times: PrayerTimes.Ready, left: Duration?) {
        val localized = ContextCompat.getContextForLanguage(context)
        val name = localized.getString(prayerNameResource(times.next.prayer, times.next.isJumuah))
        val time = formatClock(times.next.time.atZone(times.zone).toLocalTime(), localized)
        val isLastMinute = left != null && left <= Duration.ofMinutes(1)
        val notification = notifications.builder(AlertChannel.Countdown, EXTRA_OPEN_READER)
            .setContentTitle(if (left == null || isLastMinute) name else formatCountdown(name, left, localized))
            .setContentText(localized.getString(R.string.alarms_reminder_text, time))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setShowWhen(isLastMinute)
            .setWhen(times.next.time.toEpochMilli())
            .setUsesChronometer(isLastMinute)
            .setChronometerCountDown(isLastMinute)
            .setDeleteIntent(dismissed())
            .build()
        notifications.post(PrayerNotifications.COUNTDOWN_ID, notification)
    }

    override fun hide() = NotificationManagerCompat.from(context).cancel(PrayerNotifications.COUNTDOWN_ID)

    private fun dismissed(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        CountdownDismissedReceiver.intent(context),
        PendingIntent.FLAG_IMMUTABLE,
    )
}
