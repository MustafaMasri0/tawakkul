package com.tawakkul.core.alarms

import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.prayertimes.City

data class AdhanRequest(
    val alarm: PrayerAlarm,
    val recording: AdhanRecording,
    val takbirOnly: Boolean,
    val volume: Float,
)

interface Announcer {
    fun play(adhan: AdhanRequest): Boolean

    fun notify(alarm: PrayerAlarm, withSound: Boolean)

    fun remind(notice: AdhkarNotice, withSound: Boolean)

    fun askToUpdateTimes(city: City)

    fun forgetUpdateQuestion()
}
