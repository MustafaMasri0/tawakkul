package com.tawakkul.core.alarms.notify

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tawakkul.core.alarms.AdhanRequest
import com.tawakkul.core.alarms.AlarmKind
import com.tawakkul.core.alarms.Announcer
import com.tawakkul.core.alarms.PrayerAlarm
import com.tawakkul.core.alarms.R
import com.tawakkul.core.alarms.adhan.AdhanService
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.formatClock
import com.tawakkul.core.designsystem.component.formatNumber
import com.tawakkul.core.designsystem.component.isArabic
import com.tawakkul.core.designsystem.component.prayerNameResource
import com.tawakkul.core.prayertimes.City
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.ceil

internal class SystemAnnouncer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notifications: PrayerNotifications,
) : Announcer {
    override fun play(adhan: AdhanRequest): Boolean = try {
        ContextCompat.startForegroundService(context, AdhanService.play(context, adhan))
        true
    } catch (_: IllegalStateException) {
        false
    }

    override fun notify(alarm: PrayerAlarm, withSound: Boolean) = notifications.show(alarm, withSound)

    override fun askToUpdateTimes(city: City) = notifications.askToUpdateTimes(city)

    override fun forgetUpdateQuestion() = notifications.forgetUpdateQuestion()
}

internal class PrayerNotifications @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    private val manager = NotificationManagerCompat.from(context)
    private val localized get() = ContextCompat.getContextForLanguage(context)

    fun adhan(alarm: PrayerAlarm): Notification {
        val stop = PendingIntent.getService(context, 0, AdhanService.stop(context), PendingIntent.FLAG_IMMUTABLE)
        return prayer(alarm, Channel.Adhan)
            .setOngoing(true)
            .setAutoCancel(false)
            .setDeleteIntent(stop)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(DesignR.drawable.designsystem_ic_close, localized.getString(R.string.alarms_stop), stop)
            .build()
    }

    fun show(alarm: PrayerAlarm, withSound: Boolean) {
        val channel = when {
            !withSound -> Channel.Silent
            alarm.kind == AlarmKind.Adhan -> Channel.Prayer
            else -> Channel.Reminders
        }
        if (alarm.kind == AlarmKind.Adhan) forgetReminder()
        post(if (alarm.kind == AlarmKind.Adhan) PRAYER_ID else REMINDER_ID, prayer(alarm, channel).build())
    }

    fun askToUpdateTimes(city: City) {
        val name = city.name(localized.resources.configuration.locales[0].isArabic)
        post(
            ZONE_ID,
            builder(Channel.Reminders, EXTRA_OPEN_PRAYER_TIMES)
                .setContentTitle(localized.getString(R.string.alarms_update_title))
                .setContentText(localized.getString(R.string.alarms_update_text, name))
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(localized.getString(R.string.alarms_update_text, name)),
                )
                .build(),
        )
    }

    fun forgetReminder() = manager.cancel(REMINDER_ID)

    fun forgetUpdateQuestion() = manager.cancel(ZONE_ID)

    private fun prayer(alarm: PrayerAlarm, channel: Channel): NotificationCompat.Builder {
        val name = localized.getString(prayerNameResource(alarm.prayer, alarm.isJumuah))
        val time = formatClock(alarm.prayerTime.atZone(ZoneId.systemDefault()).toLocalTime(), localized)
        val (title, text) = when (alarm.kind) {
            AlarmKind.Adhan -> name to localized.getString(R.string.alarms_prayer_text, time)

            AlarmKind.Reminder -> {
                val minutes = ceil(
                    Duration.between(clock.instant(), alarm.prayerTime).toMillis() / MINUTE_MILLIS,
                ).toInt()
                val number = formatNumber(minutes, localized.resources.configuration.locales[0])
                localized.getString(R.string.alarms_reminder_title, name, number) to
                    localized.getString(R.string.alarms_reminder_text, time)
            }

            AlarmKind.Iqama ->
                localized.getString(R.string.alarms_iqama_title, name) to
                    localized.getString(R.string.alarms_iqama_text, time)
        }
        return builder(channel, EXTRA_OPEN_READER)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(if (channel == Channel.Adhan) NotificationCompat.CATEGORY_ALARM else REMINDER)
    }

    private fun builder(channel: Channel, destination: String): NotificationCompat.Builder {
        manager.createNotificationChannel(channel.build())
        return NotificationCompat.Builder(context, channel.name)
            .setSmallIcon(DesignR.drawable.designsystem_ic_schedule)
            .setContentIntent(open(destination))
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
    }

    private fun Channel.build(): NotificationChannelCompat = NotificationChannelCompat.Builder(name, importance)
        .setName(localized.getString(title))
        .apply {
            if (!sounds) {
                setSound(null, null)
                setVibrationEnabled(false)
            }
        }
        .build()

    private fun open(destination: String): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.putExtra(destination, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            if (destination == EXTRA_OPEN_PRAYER_TIMES) ZONE_ID else PRAYER_ID,
            launch,
            PendingIntent.FLAG_IMMUTABLE,
        )
    }

    @SuppressLint("MissingPermission")
    private fun post(id: Int, notification: Notification) {
        if (manager.areNotificationsEnabled()) manager.notify(id, notification)
    }

    private enum class Channel(@StringRes val title: Int, val importance: Int, val sounds: Boolean) {
        Adhan(R.string.alarms_channel_adhan, NotificationManagerCompat.IMPORTANCE_HIGH, sounds = false),
        Prayer(R.string.alarms_channel_prayer, NotificationManagerCompat.IMPORTANCE_HIGH, sounds = true),
        Silent(R.string.alarms_channel_silent, NotificationManagerCompat.IMPORTANCE_LOW, sounds = false),
        Reminders(R.string.alarms_channel_reminders, NotificationManagerCompat.IMPORTANCE_DEFAULT, sounds = true),
    }

    companion object {
        const val PRAYER_ID = 3_001
        const val REMINDER_ID = 3_002
        const val ZONE_ID = 3_003
        private const val MINUTE_MILLIS = 60_000.0
        private const val REMINDER = NotificationCompat.CATEGORY_REMINDER
    }
}

const val EXTRA_OPEN_READER = "com.tawakkul.open_reader"
const val EXTRA_OPEN_PRAYER_TIMES = "com.tawakkul.open_prayer_times"
