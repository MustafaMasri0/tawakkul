package com.tawakkul.core.alarms

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

enum class RingerState { Normal, Quiet, InCall }

interface Ringer {
    val state: RingerState

    val isQuiet: Boolean
}

internal class SystemRinger @Inject constructor(@ApplicationContext context: Context) : Ringer {
    private val audio = checkNotNull(context.getSystemService<AudioManager>())
    private val notifications = checkNotNull(context.getSystemService<NotificationManager>())

    override val state: RingerState
        get() = when {
            audio.mode in Calls -> RingerState.InCall
            isQuiet -> RingerState.Quiet
            else -> RingerState.Normal
        }

    override val isQuiet: Boolean
        get() = audio.ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            notifications.currentInterruptionFilter in DoNotDisturb

    private companion object {
        val Calls = setOf(
            AudioManager.MODE_RINGTONE,
            AudioManager.MODE_IN_CALL,
            AudioManager.MODE_IN_COMMUNICATION,
        )
        val DoNotDisturb = setOf(
            NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            NotificationManager.INTERRUPTION_FILTER_ALARMS,
            NotificationManager.INTERRUPTION_FILTER_NONE,
        )
    }
}
