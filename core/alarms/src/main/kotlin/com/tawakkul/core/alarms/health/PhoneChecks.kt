package com.tawakkul.core.alarms.health

import android.app.ActivityManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import com.tawakkul.core.alarms.notify.AlertChannel
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerSound
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

data class PhoneState(
    val showsNotifications: Boolean = true,
    val hidesSomeNotifications: Boolean = false,
    val hiddenPrayers: Set<Prayer> = emptySet(),
    val restrictsBattery: Boolean = false,
    val alarmVolumeIsOff: Boolean = false,
    val pausesUnusedApps: Boolean = false,
    val maker: PhoneMaker? = null,
)

enum class PhoneMaker {
    Samsung,
    Xiaomi,
    Huawei,
    Oppo,
    Vivo,
    ;

    internal companion object {
        fun of(manufacturer: String): PhoneMaker? = when (manufacturer.lowercase()) {
            "samsung" -> Samsung
            "xiaomi", "redmi", "poco" -> Xiaomi
            "huawei", "honor" -> Huawei
            "oppo", "realme", "oneplus" -> Oppo
            "vivo", "iqoo" -> Vivo
            else -> null
        }
    }
}

fun interface PhoneChecks {
    fun check(settings: AlertSettings, adhkar: AdhkarSettings): PhoneState
}

internal class SystemPhoneChecks @Inject constructor(@ApplicationContext private val context: Context) : PhoneChecks {
    private val notifications = NotificationManagerCompat.from(context)

    override fun check(settings: AlertSettings, adhkar: AdhkarSettings) = PhoneState(
        showsNotifications = notifications.areNotificationsEnabled(),
        hidesSomeNotifications = (settings.channels() + adhkar.channels()).any(::isBlocked),
        hiddenPrayers = settings.hiddenPrayers(),
        restrictsBattery = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            context.getSystemService<ActivityManager>()?.isBackgroundRestricted == true,
        alarmVolumeIsOff = context.getSystemService<AudioManager>()?.getStreamVolume(AudioManager.STREAM_ALARM) == 0,
        pausesUnusedApps = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            !context.packageManager.isAutoRevokeWhitelisted,
        maker = PhoneMaker.of(Build.MANUFACTURER),
    )

    private fun AlertSettings.hiddenPrayers(): Set<Prayer> = when {
        !notifications.areNotificationsEnabled() -> Prayer.entries.toSet()

        isBlocked(AlertChannel.Silent) -> Prayer.entries.filterTo(mutableSetOf()) {
            alerts(it).sound ==
                PrayerSound.Silent
        }

        else -> emptySet()
    }

    private fun isBlocked(channel: AlertChannel) = notifications.getNotificationChannelCompat(channel.name)
        ?.importance == NotificationManagerCompat.IMPORTANCE_NONE

    private fun AdhkarSettings.channels() =
        setOf(AlertChannel.Adhkar).filter { remindersOn(notifications.areNotificationsEnabled()).isNotEmpty() }

    private fun AlertSettings.channels(): Set<AlertChannel> = Prayer.entries.flatMapTo(mutableSetOf()) { prayer ->
        val alerts = alerts(prayer)
        listOfNotNull(
            AlertChannel.Adhan.takeIf { alerts.isAudible },
            AlertChannel.Prayer.takeIf { alerts.isAudible },
            AlertChannel.Silent.takeIf { alerts.sound == PrayerSound.Silent },
            AlertChannel.Reminders.takeIf { alerts.reminderMinutes != null || alerts.iqamaReminder },
        )
    }
}
