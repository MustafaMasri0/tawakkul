package com.tawakkul.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Countdown
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.model.SilentMode
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AlertSettingsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun startsQuietAndRemembersEveryChoice() = runTest {
        val dataSource = AlertSettingsDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                folder.newFile("alerts.preferences_pb").also { it.delete() }
            },
        )
        assertFalse(dataSource.settings.first().isOn)
        assertFalse(dataSource.settings.first().adhanAnswered)

        val fajr = PrayerAlerts(PrayerSound.Short, playsOnSilent = true, reminderMinutes = 30, iqamaReminder = true)
        val chosen = AlertSettings(
            adhanAnswered = true,
            prayers = Prayer.entries.associateWith { if (it == Prayer.Fajr) fajr else PrayerAlerts() },
            muezzin = Muezzin.AliMulla,
            fajrMuezzin = Muezzin.Alafasy,
            volume = 0.3f,
            silentMode = SilentMode(
                isOn = true,
                minutes = 35,
                lastStart = Instant.ofEpochSecond(100),
                lastPrayer = Prayer.Asr,
                until = Instant.ofEpochSecond(200),
            ),
            countdown = Countdown(isOn = true, hiddenUntil = Instant.ofEpochSecond(300)),
            hiddenProblems = setOf(AlertProblem.Battery),
        )
        dataSource.update { chosen }
        assertEquals(chosen, dataSource.settings.first())

        dataSource.update { it.copy(prayers = it.prayers + (Prayer.Fajr to PrayerAlerts())) }
        assertEquals(PrayerAlerts(), dataSource.settings.first().alerts(Prayer.Fajr))

        dataSource.update { it.copy(silentMode = SilentMode(), countdown = Countdown()) }
        assertEquals(SilentMode(), dataSource.settings.first().silentMode)
        assertEquals(Countdown(), dataSource.settings.first().countdown)
    }
}
