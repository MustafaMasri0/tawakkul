package com.tawakkul.core.model

object ArabicSearchText {
    private val rules: Rules by lazy {
        val source = checkNotNull(ArabicSearchText::class.java.getResourceAsStream(RULES)) { "missing $RULES" }
        Rules.parse(source.bufferedReader().readLines())
    }

    fun normalize(text: String): String {
        val folded = StringBuilder(text.length)
        for (char in text) {
            folded.append(fold(char) ?: " ")
        }
        return folded.split(' ').filter(String::isNotEmpty).joinToString(" ")
    }

    internal fun fold(char: Char): String? {
        val code = char.code
        return when {
            rules.removed(code) -> ""
            code in rules.fold -> rules.fold.getValue(code)?.toString().orEmpty()
            rules.letter(code) -> char.toString()
            else -> null
        }
    }

    fun words(text: String): List<String> = normalize(text).split(' ').filter(String::isNotEmpty)

    fun searchForms(word: String): List<String> = listOf(word) + rules.strip
        .filter { word.startsWith(it) && word.length - it.length >= MIN_STRIPPED_LENGTH }
        .map { word.removePrefix(it) }

    fun queryForms(word: String): List<String> {
        val article = rules.strip.minBy(String::length)
        if (!word.startsWith(article)) return listOf(word)
        return listOf(word) + rules.strip
            .filter { it.length > article.length && it.endsWith(article) }
            .map { it.removeSuffix(article) + word }
    }

    fun containsArabic(text: String): Boolean = text.any { rules.letter(it.code) || it.code in rules.fold }

    fun westernDigits(text: String): String = buildString(text.length) {
        for (char in text) {
            append(
                when (char) {
                    in '٠'..'٩' -> '0' + (char - '٠')
                    in '۰'..'۹' -> '0' + (char - '۰')
                    else -> char
                },
            )
        }
    }

    private class Rules(
        val remove: List<IntRange>,
        val fold: Map<Int, Char?>,
        val letters: List<IntRange>,
        val strip: List<String>,
    ) {
        fun removed(code: Int) = remove.any { code in it }

        fun letter(code: Int) = letters.any { code in it }

        companion object {
            fun parse(lines: List<String>): Rules {
                val remove = mutableListOf<IntRange>()
                val fold = mutableMapOf<Int, Char?>()
                val letters = mutableListOf<IntRange>()
                val strip = mutableListOf<String>()
                lines.map { it.trim().split(' ') }.filter { it.first().isNotEmpty() }.forEach { parts ->
                    when (parts.first()) {
                        "remove" -> remove += parts.drop(1).map(::range)
                        "fold" -> fold[parts[1].toInt(HEX)] = parts.getOrNull(2)?.toInt(HEX)?.toChar()
                        "letters" -> letters += parts.drop(1).map(::range)
                        "strip" -> strip += parts.drop(1).map(::letters)
                        else -> error("unknown rule ${parts.first()}")
                    }
                }
                return Rules(remove, fold, letters, strip)
            }

            private fun letters(value: String): String =
                value.split(',').map { it.toInt(HEX).toChar() }.joinToString("")

            private fun range(value: String): IntRange {
                val bounds = value.split('-').map { it.toInt(HEX) }
                return bounds.first()..bounds.last()
            }
        }
    }

    private const val RULES = "/com/tawakkul/core/model/arabic-search-folding.txt"
    private const val HEX = 16
    private const val MIN_STRIPPED_LENGTH = 3
}
