package com.tawakkul.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import java.time.Instant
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
class AdhkarSettingsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun startsWithMorningAndEveningAndRemembersEveryChoice() = runTest {
        val dataSource = AdhkarSettingsDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                folder.newFile("adhkar.preferences_pb").also { it.delete() }
            },
        )
        assertEquals(AdhkarSettings(), dataSource.settings.first())
        assertEquals(AdhkarReminder.AroundTheDay, dataSource.settings.first().reminders)

        val chosen = AdhkarSettings(
            textSize = 32,
            translation = false,
            transliteration = true,
            plainReading = true,
            vibration = false,
            reminders = setOf(AdhkarReminder.Sleep, AdhkarReminder.AfterIsha),
            remindersChosen = true,
            sleepTime = LocalTime.of(23, 45),
            timesAskedToRemind = 1,
            timesSleepOffered = 2,
            closed = mapOf(AdhkarSet.Evening to Instant.ofEpochMilli(1_500)),
        )
        dataSource.update { chosen }
        assertEquals(chosen, dataSource.settings.first())

        dataSource.update { it.copy(reminders = emptySet(), closed = emptyMap()) }
        assertEquals(emptySet<AdhkarReminder>(), dataSource.settings.first().reminders)
        assertEquals(emptyMap<AdhkarSet, Instant>(), dataSource.settings.first().closed)
    }
}
