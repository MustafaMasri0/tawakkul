package com.tawakkul.feature.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.data.BookmarkRepository
import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.data.LiveStateRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.data.TranslationRepository
import com.tawakkul.core.model.Bookmark
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.SurahProgress
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.progressAt
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.navigation.ReaderRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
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

@Suppress("TooManyFunctions")
@HiltViewModel(assistedFactory = ReaderViewModel.Factory::class)
class ReaderViewModel @AssistedInject constructor(
    @Assisted route: ReaderRoute,
    @Assisted language: String,
    private val savedState: SavedStateHandle,
    private val quran: QuranRepository,
    translations: TranslationRepository,
    private val positions: ReadingPositionRepository,
    private val settings: ReadingSettingsRepository,
    listeningSettings: ListeningSettingsRepository,
    private val bookmarks: BookmarkRepository,
    private val recentPlaces: RecentPlaceRepository,
    private val liveStates: LiveStateRepository,
    player: RecitationPlayer,
    follow: RecitationFollow,
) : ViewModel() {
    private val reading = MutableStateFlow<Reading?>(null)
    private val loaded = LoadedPages(quran, translations, settings, language)
    private var surahs: List<Surah> = emptyList()
    private var settleJob: Job? = null
    private var viewJob: Job? = null
    private var jumpJob: Job? = null
    private var highlightJob: Job? = null
    private var move = route.move
    private var jumping = false
    private val bookmarkLock = Mutex()

    private val selector = VerseSelector(viewModelScope, quran, loaded)
    private val companion = RecitationCompanion(viewModelScope, quran, player, follow, listeningSettings)
    private var companionJob: Job? = null

    private val chrome =
        combine(
            settings.settings,
            liveStates.liveState,
            bookmarks.bookmarks(),
            selector.selection,
            companion.recitation,
            ::Chrome,
        )

    val abandonedPlays: Flow<Unit> = player.abandonedRequests

    val uiState: StateFlow<ReaderUiState> = combine(reading, loaded.pages, loaded.translations, chrome) {
            reading,
            pages,
            translations,
            chrome,
        ->
        val content = reading?.let { pages[it.page] }
        if (reading == null || content == null) {
            ReaderUiState.Loading
        } else {
            val place = if (chrome.settings.view == ReadingView.Mushaf &&
                !reading.onJump
            ) {
                reading.pageStart
            } else {
                reading.top
            }
            ReaderUiState.Ready(
                page = reading.page,
                pages = pages,
                progress = place.progress,
                juz = place.juz,
                shown = place.verse,
                anchor = reading.top.verse,
                readingPosition = reading.position,
                highlight = reading.highlight,
                backTo = reading.backTo,
                jump = reading.jump,
                settings = chrome.settings,
                liveState = chrome.liveState,
                recitation = chrome.recitation,
                bookmarkedPages = chrome.bookmarks.versesOf(BookmarkKind.Page),
                bookmarkedVerses = chrome.bookmarks.versesOf(BookmarkKind.Verse),
                selection = chrome.selection,
                surahs = surahs,
                translations = translations.takeIf { chrome.settings.view == ReadingView.VerseByVerse }.orEmpty(),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ReaderUiState.Loading)

    init {
        if (route.verse != null && savedState.get<String>(TOP_VERSE) == null) companion.stopFollowing()
        companion.followed.onEach(::followTo).launchIn(viewModelScope)
        viewModelScope.launch {
            surahs = quran.surahs()
            val saved = positions.position().first()?.let { quran.verse(it) }
            val start = saved ?: quran.pageVerses(MushafEdition.MadaniV1.pages.first).first()
            val restored = savedState.get<String>(TOP_VERSE)?.let { quran.verse(VerseKey.parse(it)) }
            val jump = route.verse?.takeIf { restored == null }?.let { quran.verse(it) }
            val opened = restored ?: jump ?: start
            val page = opened.page
            val first = loaded.around(page).page.verses.first()
            reading.value = Reading(
                page = page,
                pageStart = quran.placeOf(first, page),
                top = quran.placeOf(opened.key, page),
                position = start.key,
                jumpPage = if (restored == null) jump?.page else savedState.get<Int>(JUMP_PAGE),
                backTo = if (restored == null) {
                    start.takeIf { jump != null && it.page != jump.page }
                } else {
                    savedState.get<String>(BACK_TO_VERSE)?.let { quran.verse(VerseKey.parse(it)) }
                },
                highlight = jump?.key?.takeIf { route.highlight },
            )
            persist()
            if (saved != null && jump != null && jump.page != saved.page) recentPlaces.add(saved.key)
            if (route.highlight && jump != null) fadeHighlight()
        }
    }

    fun onDismissLiveState(state: LiveState) {
        viewModelScope.launch { liveStates.dismiss(state) }
    }

    fun onRouteChange(route: ReaderRoute) {
        val target = route.verse
        if (route.move == move || target == null) return
        move = route.move
        jumping = true
        companion.stopFollowing()
        jumpJob?.cancel()
        jumpJob = viewModelScope.launch {
            reading.filterNotNull().first()
            settleJob?.join()
            val verse = quran.verse(target)
            if (verse == null) {
                jumping = false
                return@launch
            }
            val pageStart = quran.placeOf(loaded.around(verse.page).page.verses.first(), verse.page)
            val top = quran.placeOf(verse.key, verse.page)
            val left = quran.verse(checkNotNull(reading.value).position)
            reading.update {
                it?.copy(
                    page = verse.page,
                    pageStart = pageStart,
                    top = top,
                    jumpPage = verse.page,
                    backTo = left?.takeIf { place -> place.page != verse.page },
                    highlight = verse.key.takeIf { route.highlight },
                    jump = PendingJump(verse, route.move),
                )
            }
            loaded.keepAround(verse.page)
            selector.clear()
            if (route.highlight) fadeHighlight()
            if (left != null && left.page != verse.page && positions.position().first() != null) {
                recentPlaces.add(left.key)
            }
        }
    }

    fun onJumpShown() {
        jumping = false
        reading.update { it?.copy(jump = null) }
    }

    fun onPageShown(page: Int) {
        settleJob?.cancel()
        if (reading.value?.page == page) return
        settle {
            val start = quran.placeOf(loaded.around(page).page.verses.first(), page)
            reading.update { it?.copy(jumpPage = it.jumpPage?.let { page }) }
            moveTo(page, start, start) { it }
        }
    }

    fun onPageSettled(page: Int) {
        settleJob?.cancel()
        companion.stopFollowing()
        if (reading.value?.page == page) return
        settle {
            val verses = loaded.around(page).page.verses
            val start = quran.placeOf(verses.first(), page)
            moveTo(page, start, start) { position -> position.takeIf { it in verses } ?: start.verse }
        }
    }

    fun onVerseSettled(verse: VerseKey) {
        settleJob?.cancel()
        companion.stopFollowing()
        if (reading.value?.top?.verse == verse) return
        settle {
            val page = quran.verse(verse)?.page ?: return@settle
            val first = loaded.around(page).page.verses.first()
            moveTo(page, quran.placeOf(first, page), quran.placeOf(verse, page)) { verse }
        }
    }

    fun onPageNeeded(page: Int) {
        viewModelScope.launch { loaded.around(page) }
    }

    fun onVerseNeeded(verse: VerseKey) {
        viewModelScope.launch {
            loaded.pageOf(verse)?.let { loaded.around(it) }
        }
    }

    fun onBackShown() {
        reading.update { it?.copy(backTo = null, jumpPage = null, highlight = null) }
    }

    fun onTogglePageBookmark(page: Int) {
        viewModelScope.launch {
            val first = quran.pageVerses(page).first().key
            bookmarkLock.withLock { bookmarks.toggle(first, BookmarkKind.Page) }
        }
    }

    fun onToggleVerseBookmark(verse: VerseKey) {
        viewModelScope.launch { bookmarkLock.withLock { bookmarks.toggle(verse, BookmarkKind.Verse) } }
    }

    fun onPlay(page: Int, top: VerseKey?) {
        viewModelScope.launch { companion.play(top ?: quran.pageVerses(page).first().key) }
    }

    fun onPlayVerses(from: VerseKey, to: VerseKey?) = companion.play(from, to)

    fun onTapWord(verse: VerseKey, word: Int) = companion.moveTo(verse, word)

    fun onPause() = companion.pause()

    fun onResume() = companion.resume()

    fun onBackToRecitation() = companion.follow()

    fun onShown(pages: IntRange) {
        companionJob?.cancel()
        companionJob = viewModelScope.launch { companion.onShown(pages) }
    }

    fun onHidden() {
        companionJob?.cancel()
        companion.onHidden()
    }

    fun onSelectVerse(verse: VerseKey) = selector.select(verse)

    fun onExtendSelection() = selector.extend()

    fun onClearSelection() = selector.clear()

    fun onViewChange(view: ReadingView) {
        viewJob?.cancel()
        viewJob = viewModelScope.launch {
            loaded.prepareFor(view)
            settings.setView(view)
        }
    }

    fun onTextSizeChange(size: Int) {
        viewModelScope.launch { settings.setTextSize(size) }
    }

    fun onLineSpacingChange(spacing: LineSpacing) {
        viewModelScope.launch { settings.setLineSpacing(spacing) }
    }

    fun onPageColourChange(colour: PageColour) {
        viewModelScope.launch { settings.setPageColour(colour) }
    }

    fun onPageNumbersChange(shown: Boolean) {
        viewModelScope.launch { settings.setPageNumbers(shown) }
    }

    fun onLanguageChange(language: String) {
        viewModelScope.launch { loaded.changeLanguage(language) }
    }

    private suspend fun followTo(verse: Verse) {
        reading.filterNotNull().first()
        if (jumping) return
        settleJob?.cancel()
        val first = loaded.around(verse.page).page.verses.first()
        moveTo(verse.page, quran.placeOf(first, verse.page), quran.placeOf(verse.key, verse.page)) { verse.key }
    }

    private fun settle(move: suspend () -> Unit) {
        settleJob?.cancel()
        if (jumping) return
        settleJob = viewModelScope.launch { move() }
    }

    private fun fadeHighlight() {
        highlightJob?.cancel()
        highlightJob = viewModelScope.launch {
            delay(HIGHLIGHT_MILLIS)
            reading.update { it?.copy(highlight = null) }
        }
    }

    private fun moveTo(page: Int, pageStart: Place, top: Place, position: (VerseKey) -> VerseKey) {
        reading.update { current ->
            current?.let {
                val onJump = it.jumpPage == page
                it.copy(
                    page = page,
                    pageStart = pageStart,
                    top = top,
                    position = if (onJump) it.position else position(it.position),
                    jumpPage = it.jumpPage.takeIf { onJump },
                    highlight = it.highlight.takeIf { onJump },
                )
            }
        }
        loaded.keepAround(page)
    }

    private fun persist() {
        reading.filterNotNull()
            .onEach {
                savedState[TOP_VERSE] = it.top.verse.toString()
                savedState[JUMP_PAGE] = it.jumpPage
                savedState[BACK_TO_VERSE] = it.backTo?.key?.toString()
            }
            .map { it.position }
            .distinctUntilChanged()
            .drop(1)
            .onEach(positions::save)
            .launchIn(viewModelScope)
    }

    private data class Chrome(
        val settings: ReadingSettings,
        val liveState: LiveState?,
        val bookmarks: List<Bookmark>,
        val selection: VerseSelection?,
        val recitation: ReaderRecitation?,
    )

    private data class Reading(
        val page: Int,
        val pageStart: Place,
        val top: Place,
        val position: VerseKey,
        val jumpPage: Int?,
        val backTo: Verse?,
        val highlight: VerseKey?,
        val jump: PendingJump? = null,
    ) {
        val onJump: Boolean get() = jumpPage == page
    }

    @AssistedFactory
    interface Factory {
        fun create(route: ReaderRoute, language: String): ReaderViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val HIGHLIGHT_MILLIS = 4_000L
        const val TOP_VERSE = "top_verse"
        const val JUMP_PAGE = "jump_page"
        const val BACK_TO_VERSE = "back_to_verse"
    }
}

private data class Place(val verse: VerseKey, val juz: Int, val progress: SurahProgress)

private suspend fun QuranRepository.placeOf(verse: VerseKey, page: Int): Place {
    val surah = surahs().first { it.number == verse.surah }
    return Place(
        verse = verse,
        juz = checkNotNull(verse(verse)).juz,
        progress = surah.progressAt(page, lastPage = surahLastPage(surah.number)),
    )
}

private fun List<Bookmark>.versesOf(kind: BookmarkKind): Set<VerseKey> =
    filter { it.kind == kind }.mapTo(mutableSetOf(), Bookmark::verse)

private suspend fun BookmarkRepository.toggle(verse: VerseKey, kind: BookmarkKind) {
    val saved = bookmarks().first().any { it.verse == verse && it.kind == kind }
    if (saved) remove(verse, kind) else add(verse, kind)
}
