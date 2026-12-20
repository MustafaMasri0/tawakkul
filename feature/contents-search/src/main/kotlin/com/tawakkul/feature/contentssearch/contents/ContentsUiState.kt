package com.tawakkul.feature.contentssearch.contents

import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey

enum class ContentsTab { Surahs, Juz, Page }

data class ContentsUiState(
    val tab: ContentsTab = ContentsTab.Surahs,
    val surahs: List<Surah> = emptyList(),
    val juzs: List<Juz> = emptyList(),
    val reading: ReadingPlace? = null,
    val continueReading: ContinuePlace? = null,
    val expandedJuz: Set<Int> = emptySet(),
    val pageCount: Int = 0,
    val pickedPage: Int = 1,
    val pickedPageSummary: PageSummary? = null,
) {
    val loaded: Boolean get() = reading != null && surahs.isNotEmpty() && juzs.isNotEmpty()
}

data class ReadingPlace(val surah: Int, val page: Int, val juz: Int, val pagesLeft: Int, val progress: Float)

data class ContinuePlace(val verse: VerseKey, val page: Int, val juz: Int)
