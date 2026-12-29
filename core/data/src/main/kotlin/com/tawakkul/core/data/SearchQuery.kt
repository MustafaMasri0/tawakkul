package com.tawakkul.core.data

import com.tawakkul.core.model.ArabicSearchText

internal class SearchQuery(words: List<String>) {
    private val forms = words.map(ArabicSearchText::queryForms)

    val isEmpty: Boolean = words.isEmpty()

    val matchExpression: String
        get() = forms.joinToString(" ") { word -> word.joinToString(" OR ") { "$it*" } }

    fun matches(word: String): Boolean =
        ArabicSearchText.searchForms(word).any { form -> forms.any { word -> word.any(form::startsWith) } }

    fun wordsFoundIn(words: List<String>): Int {
        val found = words.flatMap(ArabicSearchText::searchForms)
        return forms.count { word -> found.any { form -> word.any(form::startsWith) } }
    }

    fun isAllIn(words: List<String>): Boolean = wordsFoundIn(words) == forms.size
}
