package com.tawakkul

import android.app.Application
import android.content.res.Configuration
import android.os.LocaleList
import androidx.work.Configuration as WorkConfiguration
import com.tawakkul.core.alarms.PrayerAlarms
import com.tawakkul.core.alarms.di.AlarmScope
import com.tawakkul.core.alarms.silence.PrayerSilence
import com.tawakkul.core.alarms.ticks.MinuteTicks
import com.tawakkul.widgets.PrayerWidgets
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class TawakkulApplication :
    Application(),
    WorkConfiguration.Provider {
    @Inject
    lateinit var alarms: PrayerAlarms

    @Inject
    lateinit var silence: PrayerSilence

    @Inject
    lateinit var ticks: MinuteTicks

    @Inject
    lateinit var widgets: PrayerWidgets

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    private lateinit var locales: LocaleList

    override val workManagerConfiguration: WorkConfiguration = WorkConfiguration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        locales = resources.configuration.locales
        alarms.start()
        silence.start()
        ticks.start()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (newConfig.locales == locales) return
        locales = newConfig.locales
        scope.launch { widgets.onLanguageChanged() }
    }
}
