package com.tawakkul.core.model

import java.text.Normalizer
import java.util.Locale

object TranslationSearchText {
    data class Token(val word: String, val range: IntRange)

    fun words(text: String): List<String> = tokens(text).map(Token::word)

    fun tokens(text: String): List<Token> {
        val tokens = mutableListOf<Token>()
        val word = StringBuilder()
        var start = 0
        var end = 0
        fun finish() {
            if (word.isNotEmpty()) tokens += Token(word.toString(), start..end)
            word.clear()
        }
        text.forEachIndexed { index, char ->
            val folded = fold(char)
            if (folded == null) {
                finish()
            } else {
                if (word.isEmpty()) start = index
                if (char !in APOSTROPHES) end = index
                word.append(folded)
            }
        }
        finish()
        return tokens
    }

    private fun fold(char: Char): String? = when {
        char in APOSTROPHES || char.category == CharCategory.NON_SPACING_MARK -> ""

        char.isDigit() -> Character.digit(char, DECIMAL).toString()

        else -> ArabicSearchText.fold(char) ?: Normalizer.normalize(char.toString(), Normalizer.Form.NFD)
            .filterNot { it.category == CharCategory.NON_SPACING_MARK }
            .lowercase(Locale.ROOT)
            .takeIf { it.isNotEmpty() && it.all(Char::isLetter) }
    }

    private const val APOSTROPHES = "'’‘ʼʿʾ`"
    private const val DECIMAL = 10
}
