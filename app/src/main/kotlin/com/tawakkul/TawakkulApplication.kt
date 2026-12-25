package com.tawakkul

import android.app.Application
import androidx.work.Configuration
import com.tawakkul.core.alarms.PrayerAlarms
import com.tawakkul.core.alarms.silence.PrayerSilence
import com.tawakkul.core.alarms.ticks.MinuteTicks
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TawakkulApplication :
    Application(),
    Configuration.Provider {
    @Inject
    lateinit var alarms: PrayerAlarms

    @Inject
    lateinit var silence: PrayerSilence

    @Inject
    lateinit var ticks: MinuteTicks

    override val workManagerConfiguration: Configuration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        alarms.start()
        silence.start()
        ticks.start()
    }
}
