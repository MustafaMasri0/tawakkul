package com.tawakkul.feature.settings

import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakePhoneSilencer
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakeReadingSettingsRepository
import com.tawakkul.core.testing.FakeRecitationDownloads
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.core.testing.SettableClock
import com.tawakkul.core.testing.alertHealth
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsHealthTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val riyadh = Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true)

    @Test
    fun someoneWhoTurnedNothingOnIsNotWarned() = runTest {
        assertEquals(AlertsHealth.OnlyAdhkar, health(riyadh, exactAllowed = true))
        assertEquals(AlertsHealth.OnlyAdhkar, health(riyadh, exactAllowed = false))
    }

    @Test
    fun withoutACityOnlyTheSleepReminderCounts() = runTest {
        assertEquals(AlertsHealth.NothingOn, health(place = null))
        assertEquals(
            AlertsHealth.OnlyAdhkar,
            health(place = null, adhkar = AdhkarSettings(reminders = setOf(AdhkarReminder.Sleep))),
        )
    }

    private suspend fun health(
        place: Place?,
        exactAllowed: Boolean = true,
        adhkar: AdhkarSettings = AdhkarSettings(),
    ): AlertsHealth {
        val places = FakePlaceRepository(place)
        val alerts = FakeAlertSettingsRepository()
        val clock = SettableClock(Instant.parse("2026-12-28T06:00:00Z"))
        val viewModel = SettingsViewModel(
            FakeReadingSettingsRepository(),
            ReciterChoice(FakeListeningSettingsRepository()),
            FakeRecitationDownloads(),
            FakeTimetableRepository(places),
            alerts,
            alertHealth(
                settings = alerts,
                places = places,
                sink = FakeAlarmSink(exactAllowed),
                phoneZone = { Cities.Riyadh.zone },
                clock = clock,
                adhkar = FakeAdhkarSettingsRepository(adhkar),
            ),
            FakePhoneSilencer(),
            clock,
        )
        return (viewModel.uiState.first { it is SettingsUiState.Ready } as SettingsUiState.Ready).alerts.health
    }
}
