package com.tawakkul.core.alarms.notify

import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat
import com.tawakkul.core.alarms.R

internal enum class AlertChannel(@StringRes val title: Int, val importance: Int, val sounds: Boolean) {
    Adhan(R.string.alarms_channel_adhan, NotificationManagerCompat.IMPORTANCE_HIGH, sounds = false),
    Prayer(R.string.alarms_channel_prayer, NotificationManagerCompat.IMPORTANCE_HIGH, sounds = true),
    Silent(R.string.alarms_channel_silent, NotificationManagerCompat.IMPORTANCE_LOW, sounds = false),
    Reminders(R.string.alarms_channel_reminders, NotificationManagerCompat.IMPORTANCE_DEFAULT, sounds = true),
    Adhkar(R.string.alarms_channel_adhkar, NotificationManagerCompat.IMPORTANCE_DEFAULT, sounds = true),
    Countdown(R.string.alarms_channel_countdown, NotificationManagerCompat.IMPORTANCE_LOW, sounds = false),
}
