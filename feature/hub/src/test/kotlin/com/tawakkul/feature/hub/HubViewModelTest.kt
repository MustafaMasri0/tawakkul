package com.tawakkul.feature.hub

import com.tawakkul.core.alarms.health.PhoneState
import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakeHiddenProblemsRepository
import com.tawakkul.core.testing.FakePhoneChecks
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerTimesRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeReadingPositionRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.core.testing.alertHealth
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class HubViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val prayerTimes = FakePrayerTimesRepository()
    private val positions = FakeReadingPositionRepository()
    private val places = FakePlaceRepository()
    private val alerts = FakeAlertSettingsRepository()
    private val adhkar = FakeAdhkarSettingsRepository(AdhkarSettings(reminders = emptySet()))
    private val hiddenProblems = FakeHiddenProblemsRepository()
    private val sink = FakeAlarmSink()
    private val phone = FakePhoneChecks()
    private val fatihah = Surah(1, "الفاتحة", "Al-Fatihah", "", 7, Revelation.Meccan, 1)
    private val baqarah = Surah(2, "البقرة", "Al-Baqarah", "", 286, Revelation.Medinan, 2)
    private val quran = FakeQuranRepository(
        surahs = listOf(fatihah, baqarah),
        verses = listOf(verse(VerseKey(1, 1), page = 1), verse(VerseKey(2, 255), page = 42)),
    )

    @Test
    fun showsThePrayerTimesAndWhereReadingStopped() = runTest(main.dispatcher) {
        val viewModel = viewModel()
        assertEquals(ReadingPlace(fatihah, ayah = 1, page = 1), viewModel.ready.reading)
        assertEquals(PrayerTimes.NoPlace, viewModel.ready.prayerTimes)

        positions.save(VerseKey(2, 255))

        assertEquals(ReadingPlace(baqarah, ayah = 255, page = 42), viewModel.ready.reading)
    }

    @Test
    fun allowingLocationSetsTheCity() = runTest(main.dispatcher) {
        val viewModel = viewModel()
        places.here = Place(Cities.Amman, Cities.Amman.coordinates, chosenByHand = false)

        viewModel.onLocationAnswer(allowed = true)

        assertEquals(Cities.Amman, places.place.value?.city)
        assertEquals(LocationSearch.Idle, viewModel.ready.location)
    }

    @Test
    fun saysWhyLocationDidNotWork() = runTest(main.dispatcher) {
        val viewModel = viewModel()

        viewModel.onLocationAnswer(allowed = false)
        assertEquals(LocationSearch.Refused, viewModel.ready.location)

        viewModel.onLocationAnswer(allowed = true)
        assertEquals(LocationSearch.NotFound, viewModel.ready.location)
    }

    @Test
    fun yesTurnsOnTheAdhanForAllFivePrayers() = runTest(main.dispatcher) {
        sink.exactAllowed.value = false
        val viewModel = viewModel()
        assertEquals(AlertsState(asksAboutTheAdhan = true), viewModel.ready.alerts)

        viewModel.onAdhanAnswer(yes = true)

        assertEquals(
            AlertsState(on = Prayer.entries.toSet(), problem = AlertProblem.ExactAlarms),
            viewModel.ready.alerts,
        )
        Prayer.entries.forEach {
            assertEquals(PrayerAlerts(PrayerSound.Adhan), alerts.settings.value.alerts(it))
        }
    }

    @Test
    fun noIsNotAskedAgainAndNothingRings() = runTest(main.dispatcher) {
        val viewModel = viewModel()

        viewModel.onAdhanAnswer(yes = false)

        assertEquals(AlertsState(), viewModel.ready.alerts)
    }

    @Test
    fun blockedNotificationsShowEveryPrayerAsOff() = runTest(main.dispatcher) {
        phone.phone = PhoneState(showsNotifications = false, hiddenPrayers = Prayer.entries.toSet())
        val viewModel = viewModel()

        viewModel.onAdhanAnswer(yes = true)
        assertEquals(AlertsState(on = emptySet(), problem = AlertProblem.Notifications), viewModel.ready.alerts)

        phone.phone = PhoneState()
        viewModel.onShown()
        assertEquals(AlertsState(on = Prayer.entries.toSet()), viewModel.ready.alerts)
    }

    @Test
    fun blockingOneKindOnlyTurnsOffTheBellsItSilences() = runTest(main.dispatcher) {
        phone.phone = PhoneState(hidesSomeNotifications = true, hiddenPrayers = setOf(Prayer.Asr))
        val viewModel = viewModel()

        viewModel.onAdhanAnswer(yes = true)

        val heard = Prayer.entries.toSet() - Prayer.Asr
        assertEquals(AlertsState(on = heard, problem = AlertProblem.SomeNotifications), viewModel.ready.alerts)
    }

    @Test
    fun aProblemPutAsideComesBackOnlyIfItHappensAgain() = runTest(main.dispatcher) {
        phone.phone = PhoneState(restrictsBattery = true)
        sink.exactAllowed.value = false
        val viewModel = viewModel()
        viewModel.onAdhanAnswer(yes = true)

        viewModel.onHideProblem(AlertProblem.Battery)
        assertEquals(AlertProblem.ExactAlarms, viewModel.ready.alerts.problem)
        viewModel.onHideProblem(AlertProblem.ExactAlarms)
        assertNull(viewModel.ready.alerts.problem)

        sink.exactAllowed.value = true
        assertEquals(setOf(AlertProblem.Battery), hiddenProblems.problems.value)
        sink.exactAllowed.value = false
        assertEquals(AlertProblem.ExactAlarms, viewModel.ready.alerts.problem)
    }

    @Test
    fun withoutAlertsNoProblemIsShown() = runTest(main.dispatcher) {
        phone.phone = PhoneState(showsNotifications = false)
        val viewModel = viewModel()

        viewModel.onAdhanAnswer(yes = false)

        assertNull(viewModel.ready.alerts.problem)
    }

    @Test
    fun someoneWithOnlyAdhkarRemindersHearsWhatBlocksThemButNotAboutExactAlarms() = runTest(main.dispatcher) {
        adhkar.settings.value = AdhkarSettings(remindersChosen = true)
        sink.exactAllowed.value = false
        val viewModel = viewModel()
        viewModel.onAdhanAnswer(yes = false)
        assertNull(viewModel.ready.alerts.problem)

        phone.phone = PhoneState(showsNotifications = false)
        viewModel.onShown()

        assertEquals(AlertProblem.Notifications, viewModel.ready.alerts.problem)
    }

    private val HubViewModel.ready get() = uiState.value as HubUiState.Ready

    private fun TestScope.viewModel(): HubViewModel {
        val health = alertHealth(alerts, sink = sink, checks = phone, adhkar = adhkar)
        return HubViewModel(prayerTimes, positions, places, quran, alerts, hiddenProblems, health).also {
            backgroundScope.launch { it.uiState.collect {} }
        }
    }

    private fun verse(key: VerseKey, page: Int) = Verse(key, page, juz = 1, hizbQuarter = 1, textUthmani = "")
}
