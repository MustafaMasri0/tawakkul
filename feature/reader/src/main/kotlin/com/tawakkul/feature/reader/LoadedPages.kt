package com.tawakkul.feature.reader

import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseTranslation
import com.tawakkul.core.quran.MushafPageContent
import com.tawakkul.core.quran.QuranRepository
import com.tawakkul.core.quran.TranslationRepository
import com.tawakkul.core.quran.mushafPage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

internal class LoadedPages(
    private val quran: QuranRepository,
    private val texts: TranslationRepository,
    private val settings: ReadingSettingsRepository,
    private var language: String,
) {
    private val mutablePages = MutableStateFlow<Map<Int, MushafPageContent>>(emptyMap())
    private val mutableTranslations = MutableStateFlow<Map<Int, Map<VerseKey, VerseTranslation>>>(emptyMap())

    val pages: StateFlow<Map<Int, MushafPageContent>> = mutablePages.asStateFlow()
    val translations: StateFlow<Map<Int, Map<VerseKey, VerseTranslation>>> = mutableTranslations.asStateFlow()

    suspend fun around(page: Int): MushafPageContent {
        val wanted = ((page - PREFETCH)..(page + PREFETCH)).filter { it in MushafEdition.MadaniV1.pages }
        val loaded = pages.value
        val fresh = wanted.filterNot(loaded::containsKey).associateWith { quran.mushafPage(it) }
        if (fresh.isNotEmpty() && translated()) translate(fresh.values)
        mutablePages.update { current -> current + fresh }
        return loaded[page] ?: fresh.getValue(page)
    }

    suspend fun pageOf(verse: VerseKey): Int? =
        pages.value.values.firstOrNull { verse in it.page.verses }?.number ?: quran.verse(verse)?.page

    fun keepAround(page: Int) {
        val kept = (page - KEEP)..(page + KEEP)
        mutablePages.update { current -> current.filterKeys { it in kept } }
        mutableTranslations.update { current -> current.filterKeys { it in kept } }
    }

    suspend fun prepareFor(view: ReadingView) {
        if (view == ReadingView.VerseByVerse) translate(pages.value.values)
    }

    suspend fun changeLanguage(language: String) {
        if (language == this.language) return
        this.language = language
        mutableTranslations.value = emptyMap()
        if (translated()) translate(pages.value.values)
    }

    suspend fun shownTranslations(first: VerseKey, last: VerseKey): Map<VerseKey, VerseTranslation> =
        if (translated()) texts.translations(first, last, language) else emptyMap()

    private suspend fun translated() = settings.settings.first().view == ReadingView.VerseByVerse

    private suspend fun translate(contents: Collection<MushafPageContent>) {
        val wanted = language
        val fresh = contents.filterNot { it.number in translations.value }.associate { content ->
            val verses = content.page.verses
            content.number to texts.translations(verses.first(), verses.last(), wanted)
        }
        if (wanted == language) mutableTranslations.update { current -> current + fresh }
    }

    private companion object {
        const val PREFETCH = 2
        const val KEEP = 4
    }
}
