package com.tawakkul.feature.reader

import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.SurahProgress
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
        val progress: SurahProgress,
        val juz: Int,
        val shown: VerseKey,
        val anchor: VerseKey,
        val readingPosition: VerseKey,
        val highlight: VerseKey?,
        val backTo: Verse?,
        val settings: ReadingSettings,
        val liveState: LiveState?,
        val recitation: ReaderRecitation? = null,
        val jump: PendingJump? = null,
        val bookmarkedPages: Set<VerseKey> = emptySet(),
        val bookmarkedVerses: Set<VerseKey> = emptySet(),
        val selection: VerseSelection? = null,
        val surahs: List<Surah> = emptyList(),
        val translations: Map<Int, Map<VerseKey, VerseTranslation>> = emptyMap(),
    ) : ReaderUiState {
        val pageBookmarked: Boolean get() = isBookmarked(page)

        val highlights: Set<VerseKey>
            get() = selection?.verses?.mapTo(mutableSetOf(), Verse::key)
                ?: setOfNotNull(highlight, recitation?.spot?.takeUnless { it.basmala }?.verse?.key)

        val highlightedBasmala: Int?
            get() = recitation?.spot?.takeIf { it.basmala && selection == null }?.verse?.key?.surah

        val canTapWords: Boolean get() = recitation?.run { status.isActive && hasWords } == true && selection == null

        val canReturnToRecitation: Boolean get() = recitation?.following == false

        fun juzOn(shown: IntRange): IntRange = if (shown.first == shown.last) {
            juz..juz
        } else {
            (pages[shown.first]?.juz ?: juz)..(pages[shown.last]?.juz ?: juz)
        }

        fun isBookmarked(page: Int): Boolean = pages[page]?.page?.verses?.first() in bookmarkedPages
    }
}

data class PendingJump(val verse: Verse, val move: String)

data class VerseSelection(
    val surah: Surah,
    val anchor: VerseKey,
    val verses: List<Verse>,
    val extending: Boolean = false,
    val translations: Map<VerseKey, VerseTranslation> = emptyMap(),
) {
    val single: Verse? get() = verses.singleOrNull()
}
