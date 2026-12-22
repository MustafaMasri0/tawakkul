package com.tawakkul.feature.reader

import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseTranslation
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.quran.MushafPageContent

sealed interface ReaderUiState {
    data object Loading : ReaderUiState

    data class Ready(
        val page: Int,
        val pages: Map<Int, MushafPageContent>,
        val surah: SurahProgress,
        val juz: Int,
        val shown: VerseKey,
        val anchor: VerseKey,
        val readingPosition: VerseKey,
        val highlight: VerseKey?,
        val backTo: Verse?,
        val settings: ReadingSettings,
        val liveState: LiveState?,
        val pageBookmarked: Boolean = false,
        val bookmarkedVerses: Set<VerseKey> = emptySet(),
        val selection: VerseSelection? = null,
        val surahs: List<Surah> = emptyList(),
        val translations: Map<Int, Map<VerseKey, VerseTranslation>> = emptyMap(),
    ) : ReaderUiState {
        val highlights: Set<VerseKey>
            get() = selection?.verses?.mapTo(mutableSetOf(), Verse::key) ?: setOfNotNull(highlight)
    }
}

data class VerseSelection(
    val surah: Surah,
    val anchor: VerseKey,
    val verses: List<Verse>,
    val extending: Boolean = false,
    val translations: Map<VerseKey, VerseTranslation> = emptyMap(),
) {
    val single: Verse? get() = verses.singleOrNull()
}

data class SurahProgress(
    val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val pagesLeft: Int,
    val fraction: Float,
)
