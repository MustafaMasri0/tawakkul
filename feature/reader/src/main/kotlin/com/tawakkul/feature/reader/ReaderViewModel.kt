package com.tawakkul.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.LiveStateRepository
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.quran.MushafPageContent
import com.tawakkul.core.quran.QuranRepository
import com.tawakkul.core.quran.mushafPage
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = ReaderViewModel.Factory::class)
class ReaderViewModel @AssistedInject constructor(
    @Assisted private val route: ReaderRoute,
    private val quran: QuranRepository,
    private val positions: ReadingPositionRepository,
    private val settings: ReadingSettingsRepository,
    liveStates: LiveStateRepository,
) : ViewModel() {
    private val reading = MutableStateFlow<Reading?>(null)
    private val pages = MutableStateFlow<Map<Int, MushafPageContent>>(emptyMap())
    private var surahs: List<Surah> = emptyList()
    private var highlightJob: Job? = null

    val uiState: StateFlow<ReaderUiState> = combine(
        reading,
        pages,
        settings.settings,
        liveStates.liveState,
    ) { reading, pages, settings, liveState ->
        val content = reading?.let { pages[it.page] }
        if (reading == null || content == null) {
            ReaderUiState.Loading
        } else {
            ReaderUiState.Ready(
                page = reading.page,
                pages = pages,
                surah = reading.surah,
                juz = content.juz,
                shown = content.page.verses.first(),
                readingPosition = reading.position,
                highlight = reading.highlight,
                backToPage = reading.backToPage,
                settings = settings,
                liveState = liveState,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ReaderUiState.Loading)

    init {
        viewModelScope.launch {
            surahs = quran.surahs()
            val saved = positions.position().first()
            val savedPage = saved?.let { quran.verse(it)?.page } ?: MushafEdition.MadaniV1.pages.first
            val jump = route.verse
            val jumpPage = jump?.let { quran.verse(it)?.page }
            val page = jumpPage ?: savedPage
            val first = loadAround(page).page.verses.first()
            reading.value = Reading(
                page = page,
                surah = progress(page, first),
                position = saved ?: first,
                jumpPage = jumpPage,
                backToPage = savedPage.takeIf { saved != null && jumpPage != null && it != jumpPage },
                highlight = jump?.takeIf { route.highlight },
            )
            if (route.highlight && jump != null) fadeHighlight()
        }
    }

    fun onPageSettled(page: Int) {
        if (reading.value?.page == page) return
        viewModelScope.launch {
            val verses = loadAround(page).page.verses
            val current = reading.value ?: return@launch
            val onJump = current.jumpPage == page
            val position = if (onJump || current.position in verses) current.position else verses.first()
            if (position != current.position) positions.save(position)
            reading.value = current.copy(
                page = page,
                surah = progress(page, verses.first()),
                position = position,
                jumpPage = current.jumpPage.takeIf { onJump },
                highlight = current.highlight.takeIf { onJump },
            )
        }
    }

    fun onBackToPageShown() {
        reading.update { it?.copy(backToPage = null, jumpPage = null, highlight = null) }
    }

    fun onPageColourChange(colour: PageColour) {
        viewModelScope.launch { settings.setPageColour(colour) }
    }

    private fun fadeHighlight() {
        highlightJob?.cancel()
        highlightJob = viewModelScope.launch {
            delay(HIGHLIGHT_MILLIS)
            reading.update { it?.copy(highlight = null) }
        }
    }

    private suspend fun loadAround(page: Int): MushafPageContent {
        val wanted = ((page - PREFETCH)..(page + PREFETCH)).filter { it in MushafEdition.MadaniV1.pages }
        val loaded = pages.value
        val fresh = wanted.filterNot(loaded::containsKey).associateWith { quran.mushafPage(it) }
        pages.update { current -> (current + fresh).filterKeys { it in (page - KEEP)..(page + KEEP) } }
        return loaded[page] ?: fresh.getValue(page)
    }

    private suspend fun progress(page: Int, first: VerseKey): SurahProgress {
        val surah = surahs.first { it.number == first.surah }
        val last = quran.surahLastPage(surah.number)
        return SurahProgress(
            number = surah.number,
            nameArabic = surah.nameArabic,
            nameEnglish = surah.nameEnglish,
            pagesLeft = last - page,
            fraction = (page - surah.firstPage + 1).toFloat() / (last - surah.firstPage + 1),
        )
    }

    private data class Reading(
        val page: Int,
        val surah: SurahProgress,
        val position: VerseKey,
        val jumpPage: Int?,
        val backToPage: Int?,
        val highlight: VerseKey?,
    )

    @AssistedFactory
    interface Factory {
        fun create(route: ReaderRoute): ReaderViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val HIGHLIGHT_MILLIS = 4_000L
        const val PREFETCH = 2
        const val KEEP = 4
    }
}
