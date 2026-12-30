package com.tawakkul.feature.adhkar

import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.SleepChoice
import com.tawakkul.core.data.AdhkarProgressRepository
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrCount
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageLine
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.model.Word
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAdhkarProgressRepository
import com.tawakkul.core.testing.FakeAdhkarRepository
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeFavoriteDhikrRepository
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationPlayer
import com.tawakkul.core.testing.FakeTranslationRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.core.testing.SettableClock
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdhkarSetViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val progress = FakeAdhkarProgressRepository(AdhkarFixtures.sets)
    private val settings = FakeAdhkarSettingsRepository()
    private val player = FakeRecitationPlayer()
    private val follow = RecitationFollow()
    private val favorites = FakeFavoriteDhikrRepository()
    private val places = FakePlaceRepository(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true))

    @Test
    fun aDhikrIsCountedUpToItsTargetAndNoFurther() = runTest {
        val viewModel = open()

        repeat(5) { viewModel.onCount(0) }

        assertEquals(3, viewModel.ready.dhikr[0].times)
        assertEquals(3, saved().said[AdhkarFixtures.forgiveness.id])
        assertTrue(viewModel.ready.dhikr[0].isSaid)
    }

    @Test
    fun theCountMovesBeforeItIsSaved() = runTest {
        val slow = object : AdhkarProgressRepository by progress {
            override suspend fun say(set: AdhkarSet, dhikr: Dhikr) = Unit
        }
        val viewModel = open(slow)

        repeat(2) { viewModel.onCount(0) }

        assertEquals(2, viewModel.ready.dhikr[0].times)
    }

    @Test
    fun reachingTheCountMovesThePlaceToTheNextDhikrStillToSay() = runTest {
        val viewModel = open()
        viewModel.onCount(1)

        repeat(3) { viewModel.onCount(0) }

        assertEquals(AdhkarFixtures.tenOrOnce.id, saved().place)
        assertEquals(2, viewModel.ready.place)
    }

    @Test
    fun aSkippedDhikrIsOfferedAtTheEnd() = runTest {
        val viewModel = open()
        repeat(3) { viewModel.onCount(0) }
        viewModel.onCount(2)

        assertEquals(listOf(1), viewModel.ready.missed)
        assertFalse(viewModel.ready.progress.isFinished)

        viewModel.onCount(1)
        assertTrue(viewModel.ready.progress.isFinished)
    }

    @Test
    fun aNewRoundStartsFreshWhileTheSetIsOpen() = runTest {
        val viewModel = open()
        repeat(2) { viewModel.onCount(0) }

        progress.startNewRound(AdhkarSet.Morning, Instant.parse("2026-12-29T03:00:00Z"))

        assertEquals(0, viewModel.ready.dhikr[0].times)
        assertEquals(0, viewModel.ready.place)
    }

    @Test
    fun aCountNotYetSavedDoesNotReachTheNextRound() = runTest {
        val slow = object : AdhkarProgressRepository by progress {
            override suspend fun say(set: AdhkarSet, dhikr: Dhikr) = Unit
        }
        val viewModel = open(slow)
        viewModel.onCount(0)

        progress.startNewRound(AdhkarSet.Morning, Instant.parse("2026-12-29T03:00:00Z"))

        assertEquals(0, viewModel.ready.dhikr[0].times)
    }

    @Test
    fun markingAsDoneFinishesTheSetWithoutCounting() = runTest {
        val viewModel = open()

        viewModel.onMarkDone(true)
        assertTrue(viewModel.ready.progress.isFinished)
        assertEquals(0, viewModel.ready.progress.saidCount)

        viewModel.onMarkDone(false)
        assertFalse(viewModel.ready.progress.isFinished)
    }

    @Test
    fun choicesAreRemembered() = runTest {
        val viewModel = open()

        viewModel.onSettingsChange { it.copy(textSize = 32, plainReading = true) }

        assertEquals(32, settings.settings.value.textSize)
        assertTrue(viewModel.ready.settings.plainReading)
    }

    @Test
    fun theHeartKeepsADhikrAndLetsItGo() = runTest {
        val viewModel = open()

        viewModel.onFavorite(AdhkarFixtures.peace.id, true)
        assertEquals(listOf(false, true, false), viewModel.ready.dhikr.map { it.isFavorite })

        viewModel.onFavorite(AdhkarFixtures.peace.id, false)
        assertEquals(emptyList<Int>(), favorites.favorites.value)
    }

    @Test
    fun versesComeFromTheirPageWithThePersonsTranslation() = runTest {
        val sets = mapOf(AdhkarSet.Morning to listOf(SetDhikr(ikhlas)))
        val viewModel = open(FakeAdhkarProgressRepository(sets), FakeAdhkarRepository(sets = sets))

        val passage = viewModel.ready.dhikr.single().passages.single()
        assertEquals(listOf(VerseKey(112, 1), VerseKey(112, 2)), passage.pages.single().verses)
        assertEquals(604, passage.pages.single().content.number)
        assertEquals("en 112:1 en 112:2", passage.translation)
        assertEquals("Al-Ikhlas", passage.surah.nameEnglish)
    }

    @Test
    fun afterFajrAndAsrTheAfterPrayerSetLeadsOn() = runTest {
        val viewModel = open(set = AdhkarSet.AfterPrayer)
        val leadsTo = Prayer.entries.associateWith { prayer ->
            progress.change(AdhkarSet.AfterPrayer) { it.copy(prayer = prayer) }
            viewModel.ready.next
        }

        assertEquals(
            mapOf(Prayer.Fajr to AdhkarSet.Morning, Prayer.Asr to AdhkarSet.Evening),
            leadsTo.filterValues { it != null },
        )

        progress.markDone(AdhkarSet.Evening, true)
        progress.change(AdhkarSet.AfterPrayer) { it.copy(prayer = Prayer.Asr) }
        assertNull(viewModel.ready.next)
    }

    @Test
    fun onlySomeoneWithoutNotificationsIsAskedAndTheAnswerIsKept() = runTest {
        val viewModel = open()
        assertFalse(viewModel.ready.asks.toRemind)

        viewModel.onNotificationsAllowed(false)
        assertTrue(viewModel.ready.asks.toRemind)
        viewModel.onQuestionShown()
        assertTrue(viewModel.ready.asks.toRemind)

        viewModel.onReminderAnswer(yes = true)
        assertFalse(viewModel.ready.asks.toRemind)
        assertEquals(AdhkarReminder.AroundTheDay, settings.settings.value.remindersOn(notificationsAllowed = false))
        assertFalse(open().also { it.onNotificationsAllowed(false) }.ready.asks.toRemind)
    }

    @Test
    fun theQuestionWaitsUntilACityMakesRemindersPossible() = runTest {
        val city = places.place.value
        places.place.value = null
        val viewModel = open().also { it.onNotificationsAllowed(false) }
        assertFalse(viewModel.ready.asks.toRemind)

        places.place.value = city

        assertTrue(viewModel.ready.asks.toRemind)
    }

    @Test
    fun aQuestionLeftUnansweredComesBackOnceAndThenCountsAsNo() = runTest {
        val asked = List(3) {
            val viewModel = open().also { it.onNotificationsAllowed(false) }
            viewModel.ready.asks.toRemind.also { if (it) viewModel.onQuestionShown() }
        }

        assertEquals(listOf(true, true, false), asked)
        assertEquals(emptySet<AdhkarReminder>(), settings.settings.value.remindersOn(notificationsAllowed = true))
    }

    @Test
    fun theSleepSetOffersItsReminder() = runTest {
        assertFalse(open().ready.asks.offersSleep)
        val viewModel = open(set = AdhkarSet.Sleep)
        assertTrue(viewModel.ready.asks.offersSleep)
        viewModel.onSleepOfferShown()
        assertTrue(viewModel.ready.asks.offersSleep)

        viewModel.onSleepAnswer(yes = true)

        assertFalse(viewModel.ready.asks.offersSleep)
        assertTrue(AdhkarReminder.Sleep in settings.settings.value.reminders)
    }

    @Test
    fun aSleepOfferTurnedDownNeverComesBack() = runTest {
        open(set = AdhkarSet.Sleep).run {
            onSleepOfferShown()
            onSleepAnswer(yes = false)
        }

        assertFalse(open(set = AdhkarSet.Sleep).ready.asks.offersSleep)
        assertFalse(AdhkarReminder.Sleep in settings.settings.value.reminders)
    }

    @Test
    fun aSleepOfferSwipedAwayComesBackOnce() = runTest {
        val offered = List(3) {
            val viewModel = open(set = AdhkarSet.Sleep)
            viewModel.ready.asks.offersSleep.also {
                if (it) viewModel.onSleepOfferShown()
                viewModel.onSleepOfferClosed()
                assertFalse(viewModel.ready.asks.offersSleep)
            }
        }

        assertEquals(listOf(true, true, false), offered)
    }

    @Test
    fun closingAnUnfinishedSetIsRemembered() = runTest {
        open().onClose()

        assertEquals(AdhkarSettings(closed = mapOf(AdhkarSet.Morning to Now)), settings.settings.value)
    }

    @Test
    fun aVersePlaysPausesAndGoesOnWithoutCounting() = runTest {
        val viewModel = openVerses()

        viewModel.onPlay(quls[0])
        assertEquals(quls[0], viewModel.ready.recited?.range)
        assertTrue(viewModel.ready.recited?.isPlaying == true)

        viewModel.onPlay(quls[0])
        assertFalse(viewModel.ready.recited?.isPlaying == true)
        assertEquals(PlaybackStatus.Paused, player.playback.value?.status)

        viewModel.onPlay(quls[0])
        assertTrue(viewModel.ready.recited?.isPlaying == true)
        player.finish()
        assertNull(viewModel.ready.recited)
        assertEquals(0, viewModel.ready.dhikr[0].times)
        assertNull(player.sleep)
    }

    @Test
    fun playingAnotherVerseReplacesTheFirst() = runTest {
        val viewModel = openVerses()
        viewModel.onPlay(quls[0])

        viewModel.onPlay(quls[1])

        assertEquals(quls[1], viewModel.ready.recited?.range)
    }

    @Test
    fun movingToAnotherDhikrStopsItsVerse() = runTest {
        val viewModel = openVerses()
        viewModel.onMoveTo(0)
        viewModel.onPlay(quls[0])
        viewModel.onMoveTo(0)
        assertTrue(viewModel.ready.recited?.isPlaying == true)

        viewModel.onMoveTo(1)

        assertNull(player.playback.value)
    }

    @Test
    fun aVersePlayedAfterTheLastCountStopsWhenThePageTurns() = runTest {
        val viewModel = openVerses()
        viewModel.onMoveTo(0)
        repeat(3) { viewModel.onCount(0) }
        viewModel.onPlay(quls[0])

        viewModel.onMoveTo(1)

        assertNull(player.playback.value)
    }

    @Test
    fun movingToAnotherDhikrLeavesOtherRecitationsAlone() = runTest {
        val viewModel = openVerses()
        viewModel.onMoveTo(0)
        player.play(VerseKey(2, 1), VerseKey(2, 5))

        viewModel.onMoveTo(1)

        assertEquals(VerseKey(2, 1), player.playback.value?.verse)
    }

    @Test
    fun scrollingOnOnePageKeepsAVersePlaying() = runTest {
        settings.settings.value = AdhkarSettings(plainReading = true)
        val viewModel = openVerses()
        viewModel.onMoveTo(0)
        viewModel.onPlay(quls[0])

        viewModel.onMoveTo(1)

        assertTrue(viewModel.ready.recited?.isPlaying == true)
    }

    @Test
    fun alMulkStopsAtTheEndOfTheSurah() = runTest {
        val viewModel = open()

        viewModel.onPlay(AlMulk)

        assertEquals(SleepChoice.EndOfRange, player.sleep)
        assertEquals(30, player.playback.value?.passage?.parts?.last()?.verse?.ayah)
    }

    private fun TestScope.openVerses(): AdhkarSetViewModel {
        val sets = mapOf(
            AdhkarSet.Morning to quls.mapIndexed { index, range ->
                SetDhikr(ikhlas.copy(id = 761 + index, parts = listOf(DhikrPart.Verses(range))))
            },
        )
        return open(FakeAdhkarProgressRepository(sets), FakeAdhkarRepository(sets = sets))
    }

    private val AdhkarSetViewModel.ready get() = uiState.value as AdhkarSetUiState.Ready

    private suspend fun saved() = progress.daily.first().sets.first { it.set == AdhkarSet.Morning }

    private fun TestScope.open(
        progress: AdhkarProgressRepository = this@AdhkarSetViewModelTest.progress,
        adhkar: FakeAdhkarRepository = FakeAdhkarRepository(sets = AdhkarFixtures.sets),
        set: AdhkarSet = AdhkarSet.Morning,
    ): AdhkarSetViewModel {
        val keys = listOf(VerseKey(112, 1), VerseKey(112, 2))
        val line = PageLine.Verses(1, 112, true, keys.map { Word(it.ayah, it, 1, "", isVerseEnd = true) })
        val quran = FakeQuranRepository(
            surahs = listOf(Surah(112, "الإخلاص", "Al-Ikhlas", "", 4, Revelation.Meccan, 604)),
            verses = keys.map { Verse(it, 604, 30, 240, "") },
            pages = listOf(QuranPage(MushafEdition.MadaniV1, 604, listOf(line))),
        )
        val viewModel = AdhkarSetViewModel(
            set,
            "en",
            adhkar,
            progress,
            settings,
            favorites,
            PassageLoader(quran, FakeTranslationRepository()),
            PassageRecital(player, follow, FakeListeningSettingsRepository()),
            places,
            SettableClock(Now),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val quls = listOf(VerseRange(112, 1, 1), VerseRange(112, 2, 2))

    private val ikhlas = Dhikr(
        id = 761,
        chapter = 27,
        parts = listOf(DhikrPart.Verses(VerseRange(112, 1, 2))),
        count = DhikrCount(3),
        source = BookText("", ""),
    )

    private companion object {
        val Now: Instant = Instant.parse("2026-12-28T06:00:00Z")
    }
}
