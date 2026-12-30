package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.FavoriteDhikrRepository
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.VerseRange
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = ChapterViewModel.Factory::class)
class ChapterViewModel @AssistedInject constructor(
    @Assisted private val number: Int,
    @Assisted private val opened: Int?,
    @Assisted language: String,
    private val adhkar: AdhkarRepository,
    private val settings: AdhkarSettingsRepository,
    private val favorites: FavoriteDhikrRepository,
    private val passageLoader: PassageLoader,
    private val recital: PassageRecital,
) : ViewModel() {
    private val language = MutableStateFlow(language)
    private val said = MutableStateFlow(emptyMap<Int, Int>())
    private val place = MutableStateFlow(opened)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val chapter: Flow<Chapter> = this.language.mapLatest(::chapter)

    private val choices = combine(settings.settings, favorites.favorites, recital.recited, ::Triple)

    val uiState: StateFlow<ChapterUiState> =
        combine(chapter, said, place, choices) { chapter, said, place, (settings, kept, recited) ->
            ChapterUiState.Ready(
                title = chapter.title,
                dhikr = chapter.dhikr.map {
                    val times = said[it.dhikr.id] ?: 0
                    it.copy(times = times, isSaid = times >= it.target, isFavorite = it.dhikr.id in kept)
                },
                settings = settings,
                place = chapter.dhikr.indexOfFirst { it.dhikr.id == place }.coerceAtLeast(0),
                canCount = chapter.canCount,
                recited = recited,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ChapterUiState.Loading)

    fun onCount(index: Int) {
        val dhikr = (uiState.value as? ChapterUiState.Ready)?.dhikr?.getOrNull(index) ?: return
        said.update { said ->
            val times = (said[dhikr.dhikr.id] ?: 0) + 1
            if (times > dhikr.target) said else said + (dhikr.dhikr.id to times)
        }
    }

    fun onMoveTo(index: Int) {
        val state = uiState.value as? ChapterUiState.Ready ?: return
        recital.turnTo(index, state.dhikr, state.isPlain)
        place.value = state.dhikr.getOrNull(index)?.dhikr?.id ?: return
    }

    fun onPlay(range: VerseRange) = recital.toggle(range)

    fun onFavorite(dhikr: Int, isFavorite: Boolean) {
        viewModelScope.launch { favorites.set(dhikr, isFavorite) }
    }

    fun onSettingsChange(change: (AdhkarSettings) -> AdhkarSettings) {
        viewModelScope.launch { settings.update(change) }
    }

    fun onLanguageChange(language: String) {
        this.language.value = language
    }

    private suspend fun chapter(language: String): Chapter {
        val dhikr = adhkar.chapter(number)
        val passages = passageLoader.load(dhikr, language)
        val chapter = adhkar.chapters().first { it.number == number }
        return Chapter(
            title = chapter.title,
            dhikr = dhikr.map { DhikrUi(it, passages = passages[it.id].orEmpty()) },
            canCount = chapter.isCounted && (opened != null || !isSaidAsASet()),
        )
    }

    private suspend fun isSaidAsASet() =
        AdhkarSet.entries.any { set -> adhkar.set(set).any { it.dhikr.chapter == number } }

    private class Chapter(val title: BookText, val dhikr: List<DhikrUi>, val canCount: Boolean)

    @AssistedFactory
    interface Factory {
        fun create(@Assisted number: Int, @Assisted opened: Int?, @Assisted language: String): ChapterViewModel
    }
}

sealed interface ChapterUiState {
    data object Loading : ChapterUiState

    data class Ready(
        val title: BookText,
        override val dhikr: List<DhikrUi>,
        override val settings: AdhkarSettings,
        override val place: Int = 0,
        val canCount: Boolean = true,
        override val recited: RecitedVerses? = null,
    ) : ChapterUiState,
        ReadingUi {
        val isPlain: Boolean get() = !canCount || settings.plainReading

        override val isFinished: Boolean get() = false

        override val isMarkedDone: Boolean get() = false

        override val missed: List<Int> get() = emptyList()

        override val hasEnd: Boolean get() = false

        override val offersAlMulk: Boolean get() = false

        override fun after(index: Int): Int = (index + 1).coerceAtMost(dhikr.lastIndex)
    }
}
