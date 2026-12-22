package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.feature.contentssearch.contents.ContentsFixtures
import org.junit.Assert.assertEquals
import org.junit.Test

class GoToParserTest {
    private val parser = GoToParser(ContentsFixtures.surahs + extraSurahs)

    @Test
    fun verseReferences() = expect(
        "2:255" to listOf(verse(2, 255)),
        "2 255" to listOf(verse(2, 255)),
        " 2 : 255 " to listOf(verse(2, 255)),
        "٢:٢٥٥" to listOf(verse(2, 255)),
        "۲:۲۵۵" to listOf(verse(2, 255)),
        "2.255" to listOf(verse(2, 255)),
        "2:300" to listOf(verse(2, 300)),
        "115:1" to emptyList(),
        "2:0" to emptyList(),
    )

    @Test
    fun pagesAndJuz() = expect(
        "page 42" to listOf(GoToTarget.Page(42)),
        "Page42" to listOf(GoToTarget.Page(42)),
        "p 42" to listOf(GoToTarget.Page(42)),
        "صفحة ٤٢" to listOf(GoToTarget.Page(42)),
        "الصفحة 42" to listOf(GoToTarget.Page(42)),
        "page 605" to emptyList(),
        "juz 3" to listOf(GoToTarget.Juz(3)),
        "Juz' 30" to listOf(GoToTarget.Juz(30)),
        "جزء ٣" to listOf(GoToTarget.Juz(3)),
        "الجزء 3" to listOf(GoToTarget.Juz(3)),
        "juz 31" to emptyList(),
    )

    @Test
    fun bareNumbersOfferEveryReading() = expect(
        "3" to listOf(GoToTarget.Surah(3), GoToTarget.Page(3), GoToTarget.Juz(3)),
        "٣" to listOf(GoToTarget.Surah(3), GoToTarget.Page(3), GoToTarget.Juz(3)),
        "42" to listOf(GoToTarget.Surah(42), GoToTarget.Page(42)),
        "300" to listOf(GoToTarget.Page(300)),
        "700" to emptyList(),
        "surah 2" to listOf(GoToTarget.Surah(2)),
        "سورة 2" to listOf(GoToTarget.Surah(2)),
    )

    @Test
    fun englishNamesWithLooseSpelling() = expect(
        "baqara" to listOf(GoToTarget.Surah(2)),
        "Al-Baqarah" to listOf(GoToTarget.Surah(2)),
        "al baqarah" to listOf(GoToTarget.Surah(2)),
        "bakara" to listOf(GoToTarget.Surah(2)),
        "surah baqara" to listOf(GoToTarget.Surah(2)),
        "fatiha" to listOf(GoToTarget.Surah(1)),
        "imran" to listOf(GoToTarget.Surah(3)),
        "al imran" to listOf(GoToTarget.Surah(3)),
        "yasin" to listOf(GoToTarget.Surah(36)),
        "Ya Seen" to listOf(GoToTarget.Surah(36)),
        "ikhlas" to listOf(GoToTarget.Surah(112)),
        "baqara 255" to listOf(verse(2, 255)),
        "Al-Baqarah 300" to listOf(verse(2, 300)),
    )

    @Test
    fun exactNamesComeBeforeLooseOnes() = expect(
        "nas" to listOf(GoToTarget.Surah(114), GoToTarget.Surah(4)),
        "nisa" to listOf(GoToTarget.Surah(4), GoToTarget.Surah(114)),
    )

    @Test
    fun arabicNamesWithoutDiacritics() = expect(
        "البقرة" to listOf(GoToTarget.Surah(2)),
        "بقرة" to listOf(GoToTarget.Surah(2)),
        "البقره" to listOf(GoToTarget.Surah(2)),
        "سورة البقرة" to listOf(GoToTarget.Surah(2)),
        "البَقَرَة" to listOf(GoToTarget.Surah(2)),
        "ال عمران" to listOf(GoToTarget.Surah(3)),
        "عمران" to listOf(GoToTarget.Surah(3)),
        "الانعام" to listOf(GoToTarget.Surah(6)),
        "البقرة ٢٥٥" to listOf(verse(2, 255)),
    )

    @Test
    fun nothingForTooLittleOrNoMatch() = expect(
        "" to emptyList(),
        "b" to emptyList(),
        "xyzzy" to emptyList(),
        "الحمد لله" to emptyList(),
    )

    @Test
    fun surahNamesWithTheArabicJoiningVowel() = expect(
        "suratul baqarah" to listOf(GoToTarget.Surah(2)),
        "Surat ul Baqarah" to listOf(GoToTarget.Surah(2)),
        "suratun nisa" to listOf(GoToTarget.Surah(4), GoToTarget.Surah(114)),
        "chapter baqarah" to listOf(GoToTarget.Surah(2)),
        "suratul baqarah 255" to listOf(verse(2, 255)),
    )

    @Test
    fun wordsFromTheTranslationAreNotNames() = expect(
        "praise allah" to emptyList(),
        "trust in allah" to emptyList(),
        "fire" to emptyList(),
        "mercy" to emptyList(),
    )

    @Test
    fun oneLetterArabicNames() = expect(
        "ق" to listOf(GoToTarget.Surah(50)),
        "ص" to listOf(GoToTarget.Surah(38)),
        "سورة ص" to listOf(GoToTarget.Surah(38)),
        "ص 5" to listOf(verse(38, 5), GoToTarget.Page(5)),
        "ب" to emptyList(),
        "الب" to listOf(GoToTarget.Surah(2)),
        "الن" to listOf(GoToTarget.Surah(4), GoToTarget.Surah(114)),
    )

    private fun expect(vararg cases: Pair<String, List<GoToTarget>>) {
        cases.forEach { (input, expected) -> assertEquals("\"$input\"", expected, parser.parse(input)) }
    }

    private fun verse(surah: Int, ayah: Int) = GoToTarget.Verse(surah, ayah)

    private companion object {
        val extraSurahs = listOf(
            Surah(36, "يس", "Ya-Sin", "Ya Sin", 83, Revelation.Meccan, 440),
            Surah(38, "ص", "Sad", "The Letter Saad", 88, Revelation.Meccan, 452),
            Surah(42, "الشورى", "Ash-Shuraa", "The Consultation", 53, Revelation.Meccan, 483),
            Surah(50, "ق", "Qaf", "The Letter Qaf", 45, Revelation.Meccan, 518),
            Surah(112, "الإخلاص", "Al-Ikhlas", "The Sincerity", 4, Revelation.Meccan, 604),
            Surah(114, "الناس", "An-Nas", "Mankind", 6, Revelation.Meccan, 604),
        )
    }
}
