package com.tawakkul.feature.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.OfflineQuranRepository
import com.tawakkul.core.quran.mushafPage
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

internal fun realReaderState(page: Int, settings: ReadingSettings = ReadingSettings()): ReaderUiState.Ready {
    val database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).allowMainThreadQueries().build()
    val repository = OfflineQuranRepository(database.quranDao())
    return runBlocking {
        val pages = listOf(page - 1, page, page + 1).filter { it in 1..604 }.associateWith { repository.mushafPage(it) }
        val content = pages.getValue(page)
        val first = content.page.verses.first()
        val surah = repository.surahs().first { it.number == first.surah }
        val last = repository.surahLastPage(surah.number)
        ReaderUiState.Ready(
            page = page,
            pages = pages,
            surah = SurahProgress(
                number = surah.number,
                nameArabic = surah.nameArabic,
                nameEnglish = surah.nameEnglish,
                pagesLeft = last - page,
                fraction = (page - surah.firstPage + 1).toFloat() / (last - surah.firstPage + 1),
            ),
            juz = content.juz,
            shown = first,
            readingPosition = first,
            highlight = null,
            backToPage = null,
            settings = settings,
            liveState = null,
            surahs = repository.surahs(),
        )
    }.also { database.close() }
}

@Composable
internal fun InLanguage(language: String, content: @Composable () -> Unit) {
    val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
}
