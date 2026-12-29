package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.DuaCollection
import com.tawakkul.core.model.DuaOwner
import com.tawakkul.core.model.Duas
import com.tawakkul.core.model.QuranDua
import com.tawakkul.core.model.VerseRange
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = DuaCollectionViewModel.Factory::class)
class DuaCollectionViewModel @AssistedInject constructor(
    @Assisted private val collection: DuaCollection,
    @Assisted language: String,
    private val adhkar: AdhkarRepository,
    private val settings: AdhkarSettingsRepository,
    private val passageLoader: PassageLoader,
    private val recital: PassageRecital,
) : ViewModel() {
    private val language = MutableStateFlow(language)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val duas = this.language.mapLatest { language ->
        when (collection) {
            DuaCollection.Quran -> fromTheQuran(Duas.ofTheQuran, language)
            DuaCollection.Prophets -> fromTheQuran(Duas.ofTheProphets, language)
            DuaCollection.Sunnah -> fromTheBook()
        }
    }

    val uiState: StateFlow<DuaCollectionUiState> =
        combine(duas, settings.settings, recital.recited) { duas, settings, recited ->
            DuaCollectionUiState.Ready(collection, duas, settings, recited)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            DuaCollectionUiState.Loading(collection),
        )

    fun onPlay(range: VerseRange) = recital.toggle(range)

    fun onSettingsChange(change: (AdhkarSettings) -> AdhkarSettings) {
        viewModelScope.launch { settings.update(change) }
    }

    fun onLanguageChange(language: String) {
        this.language.value = language
    }

    private suspend fun fromTheQuran(duas: List<QuranDua>, language: String): List<DuaUi> =
        duas.zip(passageLoader.load(duas.map(QuranDua::verses), language)) { dua, passage ->
            DuaUi.FromQuran(passage, dua.owner)
        }

    private suspend fun fromTheBook(): List<DuaUi> {
        val titles = adhkar.chapters().associate { it.number to it.title }
        return adhkar.dhikr(Duas.ofTheSunnah).map { DuaUi.FromBook(DhikrUi(it), titles.getValue(it.chapter)) }
    }

    @AssistedFactory
    interface Factory {
        fun create(collection: DuaCollection, language: String): DuaCollectionViewModel
    }
}

sealed interface DuaCollectionUiState {
    val collection: DuaCollection

    data class Loading(override val collection: DuaCollection) : DuaCollectionUiState

    data class Ready(
        override val collection: DuaCollection,
        val duas: List<DuaUi>,
        val settings: AdhkarSettings,
        val recited: RecitedVerses? = null,
    ) : DuaCollectionUiState
}

sealed interface DuaUi {
    data class FromQuran(val passage: Passage, val owner: DuaOwner?) : DuaUi

    data class FromBook(val dhikr: DhikrUi, val chapter: BookText) : DuaUi
}
