package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.TranslationSearchText
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.quran.QuranSearchRepository
import com.tawakkul.core.quran.TranslationSearchRepository

internal data class SearchRequest(val text: String, val scope: SearchScope, val language: String)

internal class VerseSearch(
    private val arabic: QuranSearchRepository,
    private val translation: TranslationSearchRepository,
) {
    suspend fun find(request: SearchRequest): SearchResults? {
        if (!request.searchable) return null
        val arabicCount =
            if (request.scope == SearchScope.Translation) 0 else arabic.countMatches(request.text)
        val translationCount =
            if (request.scope == SearchScope.Arabic) 0 else translation.countMatches(request.text, request.language)
        return SearchResults(
            arabic = VerseResults(arabicCount).withMore(request, ::arabicMatches),
            translation = VerseResults(translationCount).withMore(request, ::translationMatches),
            offersTranslation = request.scope == SearchScope.Arabic && arabicCount == 0 &&
                translation.countMatches(request.text, request.language) > 0,
        )
    }

    suspend fun more(request: SearchRequest, results: SearchResults): SearchResults = if (results.arabic.complete) {
        results.copy(translation = results.translation.withMore(request, ::translationMatches))
    } else {
        results.copy(arabic = results.arabic.withMore(request, ::arabicMatches))
    }

    private suspend fun arabicMatches(request: SearchRequest, offset: Int) =
        arabic.matches(request.text, offset, PAGE_SIZE)

    private suspend fun translationMatches(request: SearchRequest, offset: Int) =
        translation.matches(request.text, request.language, offset, PAGE_SIZE)

    private suspend fun VerseResults.withMore(
        request: SearchRequest,
        load: suspend (SearchRequest, Int) -> List<VerseMatch>,
    ): VerseResults = if (complete) this else copy(matches = matches + load(request, matches.size))

    private val SearchRequest.searchable: Boolean
        get() = TranslationSearchText.words(text).sumOf { it.count(Char::isLetter) } >= MIN_SEARCH_LETTERS

    private companion object {
        const val PAGE_SIZE = 40
        const val MIN_SEARCH_LETTERS = 2
    }
}
