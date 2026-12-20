package com.tawakkul.feature.reader

import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.VerseKey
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
        val readingPosition: VerseKey,
        val highlight: VerseKey?,
        val backToPage: Int?,
        val settings: ReadingSettings,
        val liveState: LiveState?,
    ) : ReaderUiState
}

data class SurahProgress(
    val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val pagesLeft: Int,
    val fraction: Float,
)
