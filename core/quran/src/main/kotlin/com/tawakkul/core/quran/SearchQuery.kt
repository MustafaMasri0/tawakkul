package com.tawakkul.core.quran

import com.tawakkul.core.model.ArabicSearchText

internal class SearchQuery(words: List<String>) {
    private val forms = words.map(ArabicSearchText::queryForms)

    val isEmpty: Boolean = words.isEmpty()

    val matchExpression: String
        get() = forms.joinToString(" ") { word -> word.joinToString(" OR ") { "$it*" } }

    fun matches(word: String): Boolean =
        ArabicSearchText.searchForms(word).any { form -> forms.any { word -> word.any(form::startsWith) } }
}
