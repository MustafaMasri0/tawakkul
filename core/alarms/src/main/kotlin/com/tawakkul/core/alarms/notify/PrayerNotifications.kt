package com.tawakkul.core.alarms.notify

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.icu.text.ListFormatter
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tawakkul.core.alarms.AdhanRequest
import com.tawakkul.core.alarms.AdhkarNotice
import com.tawakkul.core.alarms.AlarmKind
import com.tawakkul.core.alarms.Announcer
import com.tawakkul.core.alarms.PrayerAlarm
import com.tawakkul.core.alarms.R
import com.tawakkul.core.alarms.adhan.AdhanService
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.adhkarSetNameResource
import com.tawakkul.core.designsystem.component.formatClock
import com.tawakkul.core.designsystem.component.formatNumber
import com.tawakkul.core.designsystem.component.isArabic
import com.tawakkul.core.designsystem.component.prayerNameResource
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.prayertimes.City
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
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

    override fun remind(notice: AdhkarNotice, withSound: Boolean) = notifications.remind(notice, withSound)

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
        return prayer(alarm, AlertChannel.Adhan)
            .setOngoing(true)
            .setAutoCancel(false)
            .setDeleteIntent(stop)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(DesignR.drawable.designsystem_ic_close, localized.getString(R.string.alarms_stop), stop)
            .build()
    }

    fun show(alarm: PrayerAlarm, withSound: Boolean) {
        val channel = when {
            !withSound -> AlertChannel.Silent
            alarm.kind == AlarmKind.Adhan -> AlertChannel.Prayer
            else -> AlertChannel.Reminders
        }
        if (alarm.kind == AlarmKind.Adhan) forgetReminder()
        post(if (alarm.kind == AlarmKind.Adhan) PRAYER_ID else REMINDER_ID, prayer(alarm, channel).build())
    }

    fun remind(notice: AdhkarNotice, withSound: Boolean) {
        val (alarm, sets) = notice
        val main = localized.getString(adhkarSetNameResource(sets.last()))
        val (title, text) = when {
            alarm.kind == AlarmKind.EveningUnfinished ->
                localized.getString(R.string.alarms_evening_unfinished) to
                    localized.getString(R.string.alarms_evening_unfinished_text, localized.time(alarm.prayerTime))

            sets.size > 1 -> main to together(sets)

            sets.last() == AdhkarSet.Sleep -> main to localized.getString(R.string.alarms_before_sleep)

            else -> main to localized.getString(
                R.string.alarms_after_prayer,
                localized.getString(prayerNameResource(alarm.prayer, alarm.isJumuah)),
            )
        }
        post(
            ADHKAR_ID,
            builder(if (withSound) AlertChannel.Adhkar else AlertChannel.Silent, EXTRA_OPEN_READER, sets)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(REMINDER)
                .build(),
        )
    }

    private fun together(sets: List<AdhkarSet>): String = when (sets) {
        listOf(AdhkarSet.AfterPrayer, AdhkarSet.Morning) ->
            localized.getString(R.string.alarms_after_prayer_and_morning)

        listOf(AdhkarSet.AfterPrayer, AdhkarSet.Evening) ->
            localized.getString(R.string.alarms_after_prayer_and_evening)

        listOf(AdhkarSet.AfterPrayer, AdhkarSet.Sleep) -> localized.getString(R.string.alarms_after_prayer_and_sleep)

        else -> ListFormatter.getInstance(localized.resources.configuration.locales[0])
            .format(sets.map { localized.getString(adhkarSetNameResource(it)) })
    }

    fun askToUpdateTimes(city: City) {
        val name = city.name(localized.resources.configuration.locales[0].isArabic)
        post(
            ZONE_ID,
            builder(AlertChannel.Reminders, EXTRA_OPEN_PRAYER_TIMES)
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

    private fun prayer(alarm: PrayerAlarm, channel: AlertChannel): NotificationCompat.Builder {
        val name = localized.getString(prayerNameResource(alarm.prayer, alarm.isJumuah))
        val time = localized.time(alarm.prayerTime)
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

            AlarmKind.Adhkar, AlarmKind.EveningUnfinished, AlarmKind.Sleep -> error("Adhkar have their own reminder")
        }
        return builder(channel, EXTRA_OPEN_READER)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(if (channel == AlertChannel.Adhan) NotificationCompat.CATEGORY_ALARM else REMINDER)
    }

    private fun Context.time(at: Instant) = formatClock(at.atZone(ZoneId.systemDefault()).toLocalTime(), this)

    fun builder(
        channel: AlertChannel,
        destination: String,
        offered: List<AdhkarSet> = emptyList(),
    ): NotificationCompat.Builder {
        manager.createNotificationChannel(channel.build())
        return NotificationCompat.Builder(context, channel.name)
            .setSmallIcon(DesignR.drawable.designsystem_ic_schedule)
            .setContentIntent(open(destination, offered))
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
    }

    private fun AlertChannel.build(): NotificationChannelCompat = NotificationChannelCompat.Builder(name, importance)
        .setName(localized.getString(title))
        .apply {
            if (!sounds) {
                setSound(null, null)
                setVibrationEnabled(false)
            }
        }
        .build()

    private fun open(destination: String, offered: List<AdhkarSet>): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.putExtra(destination, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (offered.isNotEmpty()) launch.putExtra(EXTRA_OFFERED_ADHKAR, offered.map { it.name }.toTypedArray())
        return PendingIntent.getActivity(
            context,
            when {
                offered.isNotEmpty() -> ADHKAR_ID
                destination == EXTRA_OPEN_PRAYER_TIMES -> ZONE_ID
                else -> PRAYER_ID
            },
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    @SuppressLint("MissingPermission")
    fun post(id: Int, notification: Notification) {
        if (manager.areNotificationsEnabled()) manager.notify(id, notification)
    }

    companion object {
        const val PRAYER_ID = 3_001
        const val REMINDER_ID = 3_002
        const val ZONE_ID = 3_003
        const val COUNTDOWN_ID = 3_004
        const val ADHKAR_ID = 3_005
        private const val MINUTE_MILLIS = 60_000.0
        private const val REMINDER = NotificationCompat.CATEGORY_REMINDER
    }
}

const val EXTRA_OPEN_READER = "com.tawakkul.open_reader"
const val EXTRA_OFFERED_ADHKAR = "com.tawakkul.offered_adhkar"
const val EXTRA_OPEN_PRAYER_TIMES = "com.tawakkul.open_prayer_times"
