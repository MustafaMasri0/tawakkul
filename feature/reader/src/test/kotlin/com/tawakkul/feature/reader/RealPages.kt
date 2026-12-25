package com.tawakkul.feature.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.data.OfflineQuranRepository
import com.tawakkul.core.data.OfflineTranslationRepository
import com.tawakkul.core.database.InstalledTranslations
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange
import com.tawakkul.core.model.progressAt
import com.tawakkul.core.quran.mushafPage
import com.tawakkul.core.quran.verseSpan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking

internal fun realSelection(vararg verses: VerseKey, extending: Boolean = false): VerseSelection {
    val database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).allowMainThreadQueries().build()
    val repository = OfflineQuranRepository(database.quranDao())
    return runBlocking {
        VerseSelection(
            surah = repository.surahs().first { it.number == verses.first().surah },
            anchor = verses.first(),
            verses = verses.map { checkNotNull(repository.verse(it)) },
            extending = extending,
        )
    }.also { database.close() }
}

internal fun realReaderState(
    page: Int,
    settings: ReadingSettings = ReadingSettings(),
    language: String = "en",
): ReaderUiState.Ready {
    val database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).allowMainThreadQueries().build()
    val repository = OfflineQuranRepository(database.quranDao())
    val installed = InstalledTranslations(ApplicationProvider.getApplicationContext(), Dispatchers.IO)
    val translationTexts = OfflineTranslationRepository(database.quranDao(), installed)
    return runBlocking {
        val pages = listOf(page - 1, page, page + 1).filter { it in 1..604 }.associateWith { repository.mushafPage(it) }
        val content = pages.getValue(page)
        val first = content.page.verses.first()
        val surah = repository.surahs().first { it.number == first.surah }
        ReaderUiState.Ready(
            page = page,
            pages = pages,
            progress = surah.progressAt(page, lastPage = repository.surahLastPage(surah.number)),
            juz = content.juz,
            shown = first,
            anchor = first,
            readingPosition = first,
            highlight = null,
            backTo = null,
            settings = settings,
            liveState = null,
            surahs = repository.surahs(),
            translations = if (settings.view == ReadingView.VerseByVerse) {
                pages.mapValues { (_, loaded) ->
                    val verses = loaded.page.verses
                    translationTexts.translations(verses.first(), verses.last(), language)
                }
            } else {
                emptyMap()
            },
        )
    }.also {
        installed.close()
        database.close()
    }
}

internal fun verseOn(page: Int, key: VerseKey) =
    Verse(key = key, page = page, juz = 1, hizbQuarter = 1, textUthmani = "")

@Composable
internal fun InLanguage(language: String, content: @Composable () -> Unit) {
    val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
}

internal fun ReaderUiState.Ready.reciting(
    verse: VerseKey,
    status: PlaybackStatus = PlaybackStatus.Playing,
    following: Boolean = true,
    basmala: Boolean = false,
    word: Int? = null,
): ReaderUiState.Ready {
    val content = pages.values.first { verse in it.page.verses }
    val spot = RecitedSpot(verseOn(content.number, verse), basmala, content.page.verseSpan(verse))
    return copy(
        recitation = ReaderRecitation(
            spot = spot,
            status = status,
            following = following,
            progress = flowOf(RecitationProgress(elapsed = 40_000L, duration = 100_000L)),
            words = flowOf(word?.let { WordRange(verse, it..it) }),
            hasWords = word != null,
        ),
    )
}
