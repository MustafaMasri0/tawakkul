package com.tawakkul.feature.prayer

import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAdhanDownloads
import com.tawakkul.core.testing.FakeAdhanSampler
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.core.testing.SettableClock
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PrayerAlertsViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val places = FakePlaceRepository(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true))
    private val iqama = IqamaTimes.parse(
        """{"updated": "2026-12-25", "countries": [{"country": "SA", "source": "https://example.com",
        "iqama": {"fajr": 25, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": 20}, "khutbah": "12:15"}]}""",
    )
    private val settings = FakeAlertSettingsRepository()
    private val adhkar = FakeAdhkarSettingsRepository()
    private val sampler = FakeAdhanSampler()
    private val downloads = FakeAdhanDownloads(emptySet())
    private val network = FakeNetworkMonitor()
    private val sink = FakeAlarmSink()
    private val clock = SettableClock(Instant.parse("2026-12-25T06:00:00Z"))

    @Test
    fun showsTodaysTimes() = runTest(main.dispatcher) {
        val times = viewModel(Prayer.Maghrib).ready.times

        assertEquals(LocalTime.of(17, 11), times.adhan)
        assertEquals(LocalTime.of(17, 21), times.iqama)
        assertFalse(times.isJumuah)
    }

    @Test
    fun onFridayDhuhrIsJumuahAndKeepsItsIqamaReminder() = runTest(main.dispatcher) {
        val times = viewModel(Prayer.Dhuhr).ready.times

        assertTrue(times.isJumuah)
        assertEquals(LocalTime.of(12, 15), times.khutbah)
        assertNull(times.iqama)
        assertTrue(times.hasIqama)
    }

    @Test
    fun choicesAreKeptForThatPrayerOnly() = runTest(main.dispatcher) {
        val viewModel = viewModel(Prayer.Asr)

        viewModel.onSoundChange(PrayerSound.Short)
        viewModel.onPlayOnSilentChange(true)
        viewModel.onReminderChange(true)
        viewModel.onReminderMinutesChange(500)
        viewModel.onIqamaReminderChange(true)

        val asr = settings.settings.value.alerts(Prayer.Asr)
        assertEquals(asr, viewModel.ready.alerts)
        assertEquals(PrayerSound.Short, asr.sound)
        assertTrue(asr.playsOnSilent && asr.iqamaReminder)
        assertEquals(60, asr.reminderMinutes)
        assertFalse(settings.settings.value.alerts(Prayer.Fajr).isOn)

        viewModel.onReminderChange(false)
        assertNull(viewModel.ready.alerts.reminderMinutes)
    }

    @Test
    fun choosingASoundAnswersTheOneTimeQuestion() = runTest(main.dispatcher) {
        viewModel(Prayer.Fajr).onSoundChange(PrayerSound.Silent)

        assertTrue(settings.settings.value.adhanAnswered)
    }

    @Test
    fun theSampleIsTheVoiceOfThatPrayer() = runTest(main.dispatcher) {
        settings.update { it.copy(fajrMuezzin = Muezzin.AliMulla) }
        val viewModel = viewModel(Prayer.Fajr)

        viewModel.onToggleSample()
        assertEquals(AdhanRecording.AliMullaFajr, sampler.sample.value.playing)
        assertTrue(viewModel.ready.sample.isPlaying)

        viewModel.onToggleSample()
        assertNull(sampler.sample.value.playing)

        viewModel.onToggleSample()
        viewModel.onHidden()
        assertNull(sampler.sample.value.playing)
    }

    @Test
    fun offlineOnlyADownloadedVoiceCanBeHeard() = runTest(main.dispatcher) {
        network.connection.value = Connection.Offline
        val viewModel = viewModel(Prayer.Isha)
        assertFalse(viewModel.ready.sample.isEnabled)

        downloads.saved.value = setOf(AdhanRecording.Alafasy)
        assertTrue(viewModel.ready.sample.isEnabled)
    }

    @Test
    fun saysAlertsMayBeLateOnlyWhenTheyAreOn() = runTest(main.dispatcher) {
        sink.exactAllowed.value = false
        val viewModel = viewModel(Prayer.Isha)
        assertFalse(viewModel.ready.mayBeLate)

        viewModel.onSoundChange(PrayerSound.Adhan)
        assertTrue(viewModel.ready.mayBeLate)
    }

    @Test
    fun eachPrayerHasItsOwnAdhkarReminder() = runTest(main.dispatcher) {
        val on = Prayer.entries.filter { viewModel(it).ready.remindsOfAdhkar }
        assertEquals(listOf(Prayer.Fajr, Prayer.Asr), on)

        val dhuhr = viewModel(Prayer.Dhuhr)
        dhuhr.onAdhkarReminderChange(true)
        assertTrue(dhuhr.ready.remindsOfAdhkar)
        viewModel(Prayer.Asr).onAdhkarReminderChange(false)

        assertEquals(setOf(AdhkarReminder.Morning, AdhkarReminder.AfterDhuhr), adhkar.settings.value.reminders)
    }

    @Test
    fun withoutNotificationsTheAdhkarReminderShowsOffUntilChosen() = runTest(main.dispatcher) {
        val viewModel = viewModel(Prayer.Asr)
        viewModel.onNotificationsAllowed(false)
        assertFalse(viewModel.ready.remindsOfAdhkar)

        viewModel.onAdhkarReminderChange(true)

        assertTrue(viewModel.ready.remindsOfAdhkar)
        assertEquals(setOf(AdhkarReminder.Evening), adhkar.settings.value.reminders)
    }

    private val PrayerAlertsViewModel.ready get() = uiState.value as PrayerAlertsUiState.Ready

    private fun TestScope.viewModel(prayer: Prayer) = PrayerAlertsViewModel(
        prayer = prayer,
        timetables = FakeTimetableRepository(places, iqama = iqama),
        settings = settings,
        adhkar = adhkar,
        sampler = sampler,
        downloads = downloads,
        network = network,
        alarms = sink,
        clock = clock,
    ).also {
        it.onNotificationsAllowed(true)
        backgroundScope.launch { it.uiState.collect {} }
    }
}
