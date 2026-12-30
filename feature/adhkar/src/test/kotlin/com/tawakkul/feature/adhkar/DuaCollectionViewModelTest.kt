package com.tawakkul.feature.adhkar

import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrCount
import com.tawakkul.core.model.DuaCollection
import com.tawakkul.core.model.DuaOwner
import com.tawakkul.core.model.Duas
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageLine
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.model.Word
import com.tawakkul.core.testing.FakeAdhkarRepository
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationPlayer
import com.tawakkul.core.testing.FakeTranslationRepository
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DuaCollectionViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val player = FakeRecitationPlayer()

    @Test
    fun theProphetsDuasNameTheirOwnerAndCarryATranslation() = runTest {
        val duas = open(DuaCollection.Prophets).ready.duas.filterIsInstance<DuaUi.FromQuran>()

        assertEquals(Duas.ofTheProphets.map { it.owner }, duas.map { it.owner })
        assertEquals(Duas.ofTheProphets.map { it.verses }, duas.map { it.passage.part })
        assertEquals(DuaOwner.Adam, duas.first().owner)
        assertEquals("en 7:23", duas.first().passage.translation)
    }

    @Test
    fun theProphetsOwnDuasComeFromTheBookUnderTheirChapter() = runTest {
        val duas = open(DuaCollection.Sunnah).ready.duas.filterIsInstance<DuaUi.FromBook>()

        assertEquals(Duas.ofTheSunnah, duas.map { it.dhikr.dhikr.id })
        assertTrue(duas.all { it.chapter == title })
    }

    @Test
    fun aDuaPlaysAndPauses() = runTest {
        val viewModel = open(DuaCollection.Quran)
        val range = VerseRange(3, 8, 8)

        viewModel.onPlay(range)
        assertEquals(range, viewModel.ready.recited?.range)

        viewModel.onPlay(range)
        assertEquals(false, viewModel.ready.recited?.isPlaying)
    }

    private val DuaCollectionViewModel.ready get() = uiState.value as DuaCollectionUiState.Ready

    private fun TestScope.open(collection: DuaCollection): DuaCollectionViewModel {
        val keys = (Duas.ofTheQuran + Duas.ofTheProphets).map { it.verses.range }.flatMap { (surah, first, last) ->
            (first..last).map { VerseKey(surah, it) }
        }.distinct()
        val lines = keys.map { key -> PageLine.Verses(1, key.surah, true, listOf(Word(1, key, 1, "", true))) }
        val quran = FakeQuranRepository(
            surahs = keys.map { it.surah }.distinct().map { Surah(it, "", "", "", 1, Revelation.Meccan, 1) },
            verses = keys.map { Verse(it, 1, 1, 1, "") },
            pages = listOf(QuranPage(MushafEdition.MadaniV1, 1, lines)),
        )
        val adhkar = FakeAdhkarRepository(
            chapters = listOf(AdhkarChapter(1, title, isCounted = true)),
            dhikr = Duas.ofTheSunnah.map { Dhikr(it, 1, emptyList(), DhikrCount(1), BookText("", "")) },
        )
        val viewModel = DuaCollectionViewModel(
            collection,
            "en",
            adhkar,
            FakeAdhkarSettingsRepository(),
            PassageLoader(quran, FakeTranslationRepository()),
            PassageRecital(player, RecitationFollow(), FakeListeningSettingsRepository()),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val title = BookText("باب", "Chapter")
}
