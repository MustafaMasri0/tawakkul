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
}

internal class SystemRinger @Inject constructor(@ApplicationContext private val context: Context) : Ringer {
    override val state: RingerState
        get() {
            val audio = checkNotNull(context.getSystemService<AudioManager>())
            val filter = checkNotNull(context.getSystemService<NotificationManager>()).currentInterruptionFilter
            return when {
                audio.mode in Calls -> RingerState.InCall
                audio.ringerMode != AudioManager.RINGER_MODE_NORMAL || filter in DoNotDisturb -> RingerState.Quiet
                else -> RingerState.Normal
            }
        }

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
