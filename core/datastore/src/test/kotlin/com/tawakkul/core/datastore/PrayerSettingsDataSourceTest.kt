package com.tawakkul.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.AsrRule
import com.tawakkul.core.prayertimes.CalculationMethod
import com.tawakkul.core.prayertimes.FarNorthRule
import com.tawakkul.core.prayertimes.PrayerSettings
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrayerSettingsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun remembersEveryChoiceAndForgetsTheClearedOnes() = runTest {
        val dataSource = PrayerSettingsDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                folder.newFile("settings.preferences_pb").also { it.delete() }
            },
        )
        val chosen = PrayerSettings(
            method = CalculationMethod.Turkey,
            asr = AsrRule.Hanafi,
            farNorth = FarNorthRule.TwilightAngle,
            minutes = mapOf(Prayer.Fajr to -4),
            hijriDays = 1,
            mosqueIqama = mapOf(Prayer.Isha to 0),
            mosqueKhutbah = LocalTime.of(13, 15),
        )
        assertEquals(PrayerSettings(), dataSource.settings.first())

        dataSource.update { chosen }
        assertEquals(chosen, dataSource.settings.first())

        dataSource.update { PrayerSettings() }
        assertEquals(PrayerSettings(), dataSource.settings.first())
    }
}
