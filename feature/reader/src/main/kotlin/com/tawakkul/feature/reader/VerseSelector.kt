package com.tawakkul.feature.reader

import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.QuranRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VerseSelector internal constructor(
    private val scope: CoroutineScope,
    private val quran: QuranRepository,
    private val loaded: LoadedPages,
) {
    private val mutableSelection = MutableStateFlow<VerseSelection?>(null)
    private var job: Job? = null

    val selection: StateFlow<VerseSelection?> = mutableSelection.asStateFlow()

    fun select(verse: VerseKey) {
        job?.cancel()
        val current = selection.value
        job = scope.launch {
            val anchor = current?.anchor?.takeIf { current.extending && it.surah == verse.surah } ?: verse
            val ayahs = if (anchor.ayah <= verse.ayah) anchor.ayah..verse.ayah else verse.ayah..anchor.ayah
            val verses = ayahs.mapNotNull { quran.verse(VerseKey(verse.surah, it)) }
            val next = VerseSelection(
                surah = quran.surahs().first { it.number == verse.surah },
                anchor = anchor,
                verses = verses,
                extending = current?.extending == true,
                translations = loaded.shownTranslations(verses.first().key, verses.last().key),
            )
            mutableSelection.compareAndSet(current, next)
        }
    }

    fun extend() {
        mutableSelection.update { it?.copy(extending = true) }
    }

    fun clear() {
        job?.cancel()
        mutableSelection.value = null
    }
}
