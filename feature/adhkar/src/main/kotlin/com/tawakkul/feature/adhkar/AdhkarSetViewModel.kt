package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarProgressRepository
import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.TranslationRepository
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.DailyAdhkar
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SetProgress
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.quran.MushafPageContent
import com.tawakkul.core.quran.mushafPage
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Suppress("TooManyFunctions")
@HiltViewModel(assistedFactory = AdhkarSetViewModel.Factory::class)
class AdhkarSetViewModel @AssistedInject constructor(
    @Assisted private val set: AdhkarSet,
    @Assisted language: String,
    private val adhkar: AdhkarRepository,
    private val progress: AdhkarProgressRepository,
    private val settings: AdhkarSettingsRepository,
    private val quran: QuranRepository,
    private val translations: TranslationRepository,
    places: PlaceRepository,
    private val clock: Clock,
) : ViewModel() {
    private val language = MutableStateFlow(language)
    private val justSaid = MutableStateFlow(emptyMap<Said, Int>())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val passages: Flow<Map<Int, List<Passage>>> = this.language.mapLatest(::passages)

    private val notificationsAllowed = MutableStateFlow(true)
    private val question = MutableStateFlow(Asking.NotYet)
    private val sleepOffer = MutableStateFlow(Asking.NotYet)
    private val asks: Flow<Asks> =
        combine(
            settings.settings,
            places.place,
            notificationsAllowed,
            question,
            sleepOffer,
        ) { settings, place, allowed, question, sleep ->
            Asks(
                toRemind = set in AskedAfter && place != null && !allowed && question.isOpen(settings.mayAskToRemind),
                offersSleep = set == AdhkarSet.Sleep && sleep.isOpen(settings.mayOfferSleep),
                sleepTime = settings.sleepTime,
            )
        }

    private val daily: Flow<DailyAdhkar> = progress.daily.onEach { daily ->
        val saved = daily.progress(set)
        justSaid.update { said -> said.filter { (key, times) -> (saved.said[key.dhikr] ?: 0) < times } }
    }

    val uiState: StateFlow<AdhkarSetUiState> =
        combine(daily, justSaid, settings.settings, passages, asks) { daily, said, settings, passages, asks ->
            val saved = daily.progress(set)
            val current = saved.copy(said = saved.said + said.filterKeys { it.round == saved.round }.byDhikr())
            AdhkarSetUiState.Ready(
                progress = current,
                dhikr = current.dhikr.map {
                    val times = current.timesSaid(it)
                    DhikrUi(it.dhikr, times, current.isSaid(it), passages[it.dhikr.id].orEmpty())
                },
                settings = settings,
                next = daily.setAfter(current),
                asks = asks,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AdhkarSetUiState.Loading(set))

    fun onCount(index: Int) {
        val state = uiState.value as? AdhkarSetUiState.Ready
        val dhikr = state?.dhikr?.getOrNull(index) ?: return
        val key = Said(state.progress.round, dhikr.dhikr.id)
        val times = maxOf(dhikr.times, justSaid.value[key] ?: 0) + 1
        if (times > dhikr.target) return
        justSaid.update { it + (key to times) }
        viewModelScope.launch { progress.say(set, dhikr.dhikr) }
        if (times == dhikr.target) onMoveTo(state.after(index))
    }

    fun onMoveTo(index: Int) {
        val state = uiState.value as? AdhkarSetUiState.Ready ?: return
        val dhikr = state.dhikr.getOrNull(index)?.dhikr ?: return
        if (dhikr.id != state.progress.place) viewModelScope.launch { progress.moveTo(set, dhikr) }
    }

    fun onMarkDone(isDone: Boolean) {
        viewModelScope.launch { progress.markDone(set, isDone) }
    }

    fun onSettingsChange(change: (AdhkarSettings) -> AdhkarSettings) {
        viewModelScope.launch { settings.update(change) }
    }

    fun onClose() {
        viewModelScope.launch { settings.update { it.copy(closed = it.closed + (set to clock.instant())) } }
    }

    fun onNotificationsAllowed(allowed: Boolean) {
        notificationsAllowed.value = allowed
    }

    fun onQuestionShown() {
        if (!question.compareAndSet(Asking.NotYet, Asking.Shown)) return
        viewModelScope.launch { settings.update(AdhkarSettings::askedToRemind) }
    }

    fun onReminderAnswer(yes: Boolean) {
        question.value = Asking.Over
        viewModelScope.launch { settings.update { it.answeringToRemind(yes) } }
    }

    fun onSleepOfferShown() {
        if (!sleepOffer.compareAndSet(Asking.NotYet, Asking.Shown)) return
        viewModelScope.launch { settings.update { it.copy(timesSleepOffered = it.timesSleepOffered + 1) } }
    }

    fun onSleepAnswer(yes: Boolean) {
        onSleepOfferClosed()
        viewModelScope.launch { settings.update { it.answeringSleep(yes) } }
    }

    fun onSleepOfferClosed() {
        sleepOffer.value = Asking.Over
    }

    fun onLanguageChange(language: String) {
        this.language.value = language
    }

    private fun DailyAdhkar.setAfter(current: SetProgress): AdhkarSet? {
        if (set != AdhkarSet.AfterPrayer) return null
        val next = when (current.prayer) {
            Prayer.Fajr -> AdhkarSet.Morning
            Prayer.Asr -> AdhkarSet.Evening
            Prayer.Dhuhr, Prayer.Maghrib, Prayer.Isha -> null
            null -> moment.takeIf { it in AskedAfter }
        }
        return next?.takeUnless { progress(it).isFinished }
    }

    private suspend fun passages(language: String): Map<Int, List<Passage>> {
        val pages = mutableMapOf<Int, MushafPageContent>()
        val surahs = quran.surahs()
        return adhkar.set(set).associate { (dhikr) ->
            dhikr.id to dhikr.parts.filterIsInstance<DhikrPart.Verses>().map { part ->
                val first = VerseKey(part.range.surah, part.range.firstAyah)
                val last = VerseKey(part.range.surah, part.range.lastAyah)
                val texts = translations.translations(first, last, language)
                Passage(
                    range = part.range,
                    surah = surahs.first { it.number == part.range.surah },
                    pages = (first.ayah..last.ayah)
                        .mapNotNull { quran.verse(VerseKey(first.surah, it)) }
                        .groupBy(Verse::page, Verse::key)
                        .map { (page, verses) ->
                            PassagePage(pages.getOrPut(page) { quran.mushafPage(page) }, verses)
                        },
                    translation = texts.values.distinct().joinToString(" ") { it.text }.ifEmpty { null },
                )
            }
        }
    }

    private fun Map<Said, Int>.byDhikr() = mapKeys { it.key.dhikr }

    private enum class Asking {
        NotYet,
        Shown,
        Over,
        ;

        fun isOpen(isDue: Boolean) = this == Shown || (this == NotYet && isDue)
    }

    private data class Said(val round: Instant?, val dhikr: Int)

    @AssistedFactory
    interface Factory {
        fun create(set: AdhkarSet, language: String): AdhkarSetViewModel
    }

    private companion object {
        val AskedAfter = setOf(AdhkarSet.Morning, AdhkarSet.Evening)
    }
}

sealed interface AdhkarSetUiState {
    val set: AdhkarSet

    data class Loading(override val set: AdhkarSet) : AdhkarSetUiState

    data class Ready(
        val progress: SetProgress,
        val dhikr: List<DhikrUi>,
        val settings: AdhkarSettings,
        val next: AdhkarSet? = null,
        val asks: Asks = Asks(),
    ) : AdhkarSetUiState {
        override val set: AdhkarSet get() = progress.set

        val endsWithMore: Boolean get() = next != null || asks.toRemind

        val place: Int get() = dhikr.indexOfFirst { it.dhikr.id == progress.place }.coerceAtLeast(0)

        val missed: List<Int> get() = progress.missed.map(progress.dhikr::indexOf)

        fun after(index: Int): Int = (index + 1 until dhikr.size).firstOrNull { !dhikr[it].isSaid } ?: dhikr.size
    }
}

data class Asks(
    val toRemind: Boolean = false,
    val offersSleep: Boolean = false,
    val sleepTime: LocalTime = AdhkarSettings.SleepTime,
)

data class DhikrUi(
    val dhikr: Dhikr,
    val times: Int = 0,
    val isSaid: Boolean = false,
    val passages: List<Passage> = emptyList(),
) {
    val target: Int get() = dhikr.count?.full ?: 0
}

data class Passage(val range: VerseRange, val surah: Surah, val pages: List<PassagePage>, val translation: String?)

data class PassagePage(val content: MushafPageContent, val verses: List<VerseKey>)
