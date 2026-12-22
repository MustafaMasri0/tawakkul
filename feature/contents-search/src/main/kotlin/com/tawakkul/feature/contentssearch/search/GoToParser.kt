package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.Surah
import java.text.Normalizer

sealed interface GoToTarget {
    data class Surah(val number: Int) : GoToTarget

    data class Verse(val surah: Int, val ayah: Int) : GoToTarget

    data class Page(val number: Int) : GoToTarget

    data class Juz(val number: Int) : GoToTarget
}

internal class GoToParser(surahs: List<Surah>, private val pageCount: Int = MushafEdition.MadaniV1.pageCount) {
    private val names = surahs.map { surah ->
        SurahNames(
            number = surah.number,
            latin = latinForms(surah.nameEnglish),
            arabic = arabicVariants(surah.nameArabic),
        )
    }

    fun parse(input: String): List<GoToTarget> {
        val text = ArabicSearchText.westernDigits(input).trim().lowercase()
        val reference = REFERENCE.matchEntire(text)
        val match = WORDS_AND_NUMBER.matchEntire(text)
        return when {
            text.isEmpty() || match == null -> emptyList()

            reference != null -> listOfNotNull(
                verse(reference.groupValues[1].toInt(), reference.groupValues[2].toInt()),
            )

            else -> wordsAndNumber(match.groupValues[1].trim(), match.groupValues[2].toIntOrNull())
        }
    }

    private fun wordsAndNumber(words: String, number: Int?): List<GoToTarget> {
        val keyword = ArabicSearchText.normalize(words).ifEmpty { words }
        return when {
            words.isEmpty() && number != null -> bareNumber(number)
            number != null && keyword in PAGE_WORDS -> byName(words, number) + listOfNotNull(page(number))
            number != null && keyword in JUZ_WORDS -> listOfNotNull(juz(number))
            number != null && keyword in SURAH_WORDS -> listOfNotNull(surah(number))
            else -> byName(words, number)
        }
    }

    private fun bareNumber(number: Int) = listOfNotNull(surah(number), page(number), juz(number))

    private fun byName(words: String, number: Int?): List<GoToTarget> {
        val matches = oneLetterSurahs(words) ?: matchingSurahs(words)
        return if (number == null) {
            matches.map(GoToTarget::Surah)
        } else {
            matches.take(1).map { GoToTarget.Verse(it, number) }
        }
    }

    private fun oneLetterSurahs(words: String): List<Int>? = words
        .takeIf(ArabicSearchText::containsArabic)
        ?.let {
            arabicVariants(it, dropSurahWord = true).singleOrNull()?.takeIf { form -> form.length < MIN_NAME_LENGTH }
        }
        ?.let { letter -> names.filter { letter in it.arabic }.map { it.number } }
        ?.takeIf(List<Int>::isNotEmpty)

    private fun matchingSurahs(words: String): List<Int> {
        val arabic = ArabicSearchText.containsArabic(words)
        val queries = if (arabic) {
            listOf(arabicVariants(words, dropSurahWord = true))
        } else {
            latinForms(words, typed = true).let { forms -> listOf(forms, forms.map(::skeleton).toSet()) }
        }.map { forms -> forms.filter { it.length >= MIN_NAME_LENGTH }.toSet() }
        if (queries.all(Set<String>::isEmpty)) return emptyList()
        return names
            .mapNotNull { name ->
                val candidates = if (arabic) {
                    listOf(name.arabic)
                } else {
                    name.latin.let {
                        listOf(it, it.map(::skeleton).toSet())
                    }
                }
                rank(queries, candidates)?.let { name.number to it }
            }
            .sortedWith(compareBy({ it.second }, { it.first }))
            .take(MAX_NAME_MATCHES)
            .map { it.first }
    }

    private fun rank(queries: List<Set<String>>, candidates: List<Set<String>>): Int? {
        val levels = queries.zip(candidates)
        val exact = levels.indexOfFirst { (query, names) -> query.any { it in names } }
        val prefix = levels.withIndex().indexOfFirst { (level, forms) ->
            val (query, names) = forms
            query.any { q -> (level == 0 || q.length >= MIN_SKELETON_PREFIX) && names.any { it.startsWith(q) } }
        }
        return when {
            exact >= 0 -> exact
            prefix >= 0 -> levels.size + prefix
            else -> null
        }
    }

    private fun surah(number: Int) = if (number in SURAHS) GoToTarget.Surah(number) else null

    private fun verse(surah: Int, ayah: Int) = if (surah in SURAHS && ayah >= 1) GoToTarget.Verse(surah, ayah) else null

    private fun page(number: Int) = if (number in 1..pageCount) GoToTarget.Page(number) else null

    private fun juz(number: Int) = if (number in JUZS) GoToTarget.Juz(number) else null

    private class SurahNames(val number: Int, val latin: Set<String>, val arabic: Set<String>)

    private companion object {
        val SURAHS = 1..114
        val JUZS = 1..30
        const val MIN_NAME_LENGTH = 2
        const val MIN_SKELETON_PREFIX = 3
        const val MAX_NAME_MATCHES = 3
        val REFERENCE = Regex("""(\d{1,3})\s*[:：.\-/\s]\s*(\d{1,3})""")
        val WORDS_AND_NUMBER = Regex("""(.*?)\s*(\d{1,4})?""")
        val PAGE_WORDS = setOf("page", "pg", "p", "صفحه", "الصفحه", "ص")
        val JUZ_WORDS = setOf("juz", "juz'", "jozz", "joz", "para", "جز", "الجز")
        val SURAH_WORDS = setOf("surah", "sura", "surat", "سوره", "السوره")
        val LATIN_ARTICLE = Regex("[aiu](l|n|r|sh?|th?|dh?|z)")
        val LATIN_SURAH_WORD = Regex("chaptir|su+ra[ht]?|su+ratu(l|n|r|sh?|th?|dh?|z)?")
        const val VOWELS = "aeiouy"
        val LATIN_FOLDS = mapOf('e' to 'i', 'o' to 'u', 'q' to 'k')

        fun latinForms(name: String, typed: Boolean = false): Set<String> {
            val letters = Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD)
                .map {
                    if (it in
                        'a'..'z'
                    ) {
                        LATIN_FOLDS[it] ?: it
                    } else if (it == '\'' || it == '‘' || it == '’') {
                        null
                    } else {
                        ' '
                    }
                }
                .filterNotNull()
                .joinToString("")
            var tokens = letters.split(' ').filter(String::isNotEmpty)
            if (typed && tokens.size > 1 && LATIN_SURAH_WORD.matches(tokens.first())) tokens = tokens.drop(1)
            val starts = if (typed) tokens.indices.take(1) else tokens.indices
            return starts.map { start -> tokens.drop(start) }
                .flatMap { rest -> listOf(rest, rest.dropArticle()) }
                .map { collapse(it.joinToString("").removeSuffix("h")) }
                .filter(String::isNotEmpty)
                .toSet()
        }

        fun arabicVariants(name: String, dropSurahWord: Boolean = false): Set<String> {
            var tokens = ArabicSearchText.words(name)
            if (dropSurahWord && tokens.size > 1 && tokens.first() in SURAH_WORDS) tokens = tokens.drop(1)
            val joined = tokens.joinToString("")
            return setOf(
                joined,
                joined.removePrefix("ال"),
                tokens.drop(1).joinToString(""),
            ).filter(String::isNotEmpty).toSet()
        }

        private fun List<String>.dropArticle() = if (size > 1 && LATIN_ARTICLE.matches(first())) drop(1) else this

        fun skeleton(form: String): String = form.filterIndexed { index, char -> index == 0 || char !in VOWELS }

        private fun collapse(word: String): String =
            word.filterIndexed { index, char -> index == 0 || char != word[index - 1] }
    }
}
