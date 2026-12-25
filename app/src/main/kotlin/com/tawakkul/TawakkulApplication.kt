package com.tawakkul

import android.app.Application
import androidx.work.Configuration
import com.tawakkul.core.alarms.PrayerAlarms
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TawakkulApplication :
    Application(),
    Configuration.Provider {
    @Inject
    lateinit var alarms: PrayerAlarms

    override val workManagerConfiguration: Configuration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        alarms.start()
    }
}
