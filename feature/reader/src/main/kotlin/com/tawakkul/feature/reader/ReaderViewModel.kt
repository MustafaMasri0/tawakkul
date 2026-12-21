package com.tawakkul.feature.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.BookmarkRepository
import com.tawakkul.core.data.LiveStateRepository
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.model.Bookmark
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.LiveState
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel(assistedFactory = ReaderViewModel.Factory::class)
class ReaderViewModel @AssistedInject constructor(
    @Assisted private val route: ReaderRoute,
    private val savedState: SavedStateHandle,
    private val quran: QuranRepository,
    private val positions: ReadingPositionRepository,
    private val settings: ReadingSettingsRepository,
    private val bookmarks: BookmarkRepository,
    private val recentPlaces: RecentPlaceRepository,
    liveStates: LiveStateRepository,
) : ViewModel() {
    private val reading = MutableStateFlow<Reading?>(null)
    private val selection = MutableStateFlow<VerseSelection?>(null)
    private val pages = MutableStateFlow<Map<Int, MushafPageContent>>(emptyMap())
    private var surahs: List<Surah> = emptyList()
    private var highlightJob: Job? = null
    private var settleJob: Job? = null
    private var selectJob: Job? = null
    private val bookmarkLock = Mutex()

    private val chrome = combine(settings.settings, liveStates.liveState, bookmarks.bookmarks(), selection, ::Chrome)

    val uiState: StateFlow<ReaderUiState> = combine(reading, pages, chrome) { reading, pages, chrome ->
        val content = reading?.let { pages[it.page] }
        if (reading == null || content == null) {
            ReaderUiState.Loading
        } else {
            val shown = content.page.verses.first()
            ReaderUiState.Ready(
                page = reading.page,
                pages = pages,
                surah = reading.surah,
                juz = content.juz,
                shown = shown,
                readingPosition = reading.position,
                highlight = reading.highlight,
                backToPage = reading.backToPage,
                settings = chrome.settings,
                liveState = chrome.liveState,
                pageBookmarked = chrome.bookmarks.any { it.kind == BookmarkKind.Page && it.verse == shown },
                bookmarkedVerses = chrome.bookmarks.filter { it.kind == BookmarkKind.Verse }.mapTo(mutableSetOf()) {
                    it.verse
                },
                selection = chrome.selection,
                surahs = surahs,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ReaderUiState.Loading)

    init {
        viewModelScope.launch {
            surahs = quran.surahs()
            val saved = positions.position().first()
            val savedPage = saved?.let { quran.verse(it)?.page } ?: MushafEdition.MadaniV1.pages.first
            val restoredPage = savedState.get<Int>(PAGE)
            val jump = route.verse.takeIf { restoredPage == null }
            val jumpPage = jump?.let { quran.verse(it)?.page }
            val page = restoredPage ?: jumpPage ?: savedPage
            val first = loadAround(page).page.verses.first()
            reading.value = Reading(
                page = page,
                surah = quran.surahProgress(surahs, page, first),
                position = saved ?: first,
                jumpPage = if (restoredPage == null) jumpPage else savedState.get<Int>(JUMP_PAGE),
                backToPage = if (restoredPage == null) {
                    savedPage.takeIf { saved != null && jumpPage != null && it != jumpPage }
                } else {
                    savedState.get<Int>(BACK_TO_PAGE)
                },
                highlight = jump?.takeIf { route.highlight },
            )
            if (route.highlight && jump != null) fadeHighlight()
            persist()
            if (saved != null && jumpPage != null && jumpPage != savedPage) recentPlaces.add(saved)
        }
    }

    fun onPageSettled(page: Int) {
        if (reading.value?.page == page) return
        settleJob?.cancel()
        settleJob = viewModelScope.launch {
            val verses = loadAround(page).page.verses
            val surah = quran.surahProgress(surahs, page, verses.first())
            reading.update { current ->
                current?.let {
                    val onJump = it.jumpPage == page
                    it.copy(
                        page = page,
                        surah = surah,
                        position = if (onJump || it.position in verses) it.position else verses.first(),
                        jumpPage = it.jumpPage.takeIf { onJump },
                        highlight = it.highlight.takeIf { onJump },
                    )
                }
            }
            pages.update { current -> current.filterKeys { it in (page - KEEP)..(page + KEEP) } }
        }
    }

    fun onBackToPageShown() {
        reading.update { it?.copy(backToPage = null, jumpPage = null, highlight = null) }
    }

    fun onTogglePageBookmark(page: Int) {
        val state = uiState.value as? ReaderUiState.Ready ?: return
        val first = state.pages[page]?.page?.verses?.first() ?: state.shown
        viewModelScope.launch { bookmarkLock.withLock { bookmarks.toggle(first, BookmarkKind.Page) } }
    }

    fun onToggleVerseBookmark(verse: VerseKey) {
        viewModelScope.launch { bookmarkLock.withLock { bookmarks.toggle(verse, BookmarkKind.Verse) } }
    }

    fun onSelectVerse(verse: VerseKey) {
        selectJob?.cancel()
        val current = selection.value
        selectJob = viewModelScope.launch {
            val surah = surahs.first { it.number == verse.surah }
            val anchor = current?.anchor?.takeIf { current.extending && it.surah == verse.surah } ?: verse
            val ayahs = if (anchor.ayah <= verse.ayah) anchor.ayah..verse.ayah else verse.ayah..anchor.ayah
            val verses = ayahs.mapNotNull { quran.verse(VerseKey(verse.surah, it)) }
            val next = VerseSelection(surah, anchor, verses, extending = current?.extending == true)
            selection.compareAndSet(current, next)
        }
    }

    fun onExtendSelection() {
        selection.update { it?.copy(extending = true) }
    }

    fun onClearSelection() {
        selectJob?.cancel()
        selection.value = null
    }

    fun onPageColourChange(colour: PageColour) {
        viewModelScope.launch { settings.setPageColour(colour) }
    }

    private fun persist() {
        reading.filterNotNull()
            .onEach {
                savedState[PAGE] = it.page
                savedState[JUMP_PAGE] = it.jumpPage
                savedState[BACK_TO_PAGE] = it.backToPage
            }
            .map { it.position }
            .distinctUntilChanged()
            .drop(1)
            .onEach(positions::save)
            .launchIn(viewModelScope)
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
        pages.update { current -> current + fresh }
        return loaded[page] ?: fresh.getValue(page)
    }

    private data class Chrome(
        val settings: ReadingSettings,
        val liveState: LiveState?,
        val bookmarks: List<Bookmark>,
        val selection: VerseSelection?,
    )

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
        const val PAGE = "page"
        const val JUMP_PAGE = "jump_page"
        const val BACK_TO_PAGE = "back_to_page"
    }
}

private suspend fun BookmarkRepository.toggle(verse: VerseKey, kind: BookmarkKind) {
    val saved = bookmarks().first().any { it.verse == verse && it.kind == kind }
    if (saved) remove(verse, kind) else add(verse, kind)
}

private suspend fun QuranRepository.surahProgress(surahs: List<Surah>, page: Int, first: VerseKey): SurahProgress {
    val surah = surahs.first { it.number == first.surah }
    val last = surahLastPage(surah.number)
    return SurahProgress(
        number = surah.number,
        nameArabic = surah.nameArabic,
        nameEnglish = surah.nameEnglish,
        pagesLeft = last - page,
        fraction = (page - surah.firstPage + 1).toFloat() / (last - surah.firstPage + 1),
    )
}
