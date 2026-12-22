package com.tawakkul.core.data

import com.tawakkul.core.database.dao.QuranDao
import com.tawakkul.core.database.model.PageLineEntity
import com.tawakkul.core.database.model.SurahEntity
import com.tawakkul.core.database.model.VerseEntity
import com.tawakkul.core.database.model.VerseStart
import com.tawakkul.core.database.model.WordWithVerse
import com.tawakkul.core.model.HizbQuarter
import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageLine
import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.model.Word
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class OfflineQuranRepository @Inject constructor(private val dao: QuranDao) : QuranRepository {
    private val surahsLock = Mutex()
    private var loadedSurahs: List<Surah>? = null

    override suspend fun page(number: Int, edition: MushafEdition): QuranPage {
        require(number in edition.pages) { "page $number is outside ${edition.pages}" }
        val lines = dao.pageLines(edition.id, number)
        val firstWord = lines.mapNotNull(PageLineEntity::firstWord).minOrNull()
        val lastWord = lines.mapNotNull(PageLineEntity::lastWord).maxOrNull()
        val words = if (firstWord == null || lastWord == null) emptyList() else dao.words(firstWord, lastWord)
        return QuranPage(edition = edition, number = number, lines = lines.map { it.toPageLine(words) })
    }

    override suspend fun verse(key: VerseKey, edition: MushafEdition): Verse? =
        dao.verse(key.surah, key.ayah)?.toVerse()

    override suspend fun surahs(): List<Surah> = surahsLock.withLock {
        loadedSurahs ?: dao.surahs().map(SurahEntity::toSurah).also { loadedSurahs = it }
    }

    override suspend fun juzs(): List<Juz> = dao.hizbQuarterStarts()
        .groupBy(VerseStart::juz)
        .map { (number, starts) ->
            val quarters = starts.map { HizbQuarter(it.hizbQuarter, VerseKey(it.surah, it.ayah), it.page) }
            Juz(number = number, start = quarters.first().start, page = quarters.first().page, quarters = quarters)
        }

    override suspend fun pageSummary(page: Int, edition: MushafEdition): PageSummary {
        require(page in edition.pages) { "page $page is outside ${edition.pages}" }
        val verses = dao.pageVerses(page)
        val ranges = verses.groupBy(VerseEntity::surah).map { (surah, inSurah) ->
            VerseRange(surah = surah, firstAyah = inSurah.first().ayah, lastAyah = inSurah.last().ayah)
        }
        return PageSummary(page = page, juz = verses.first().juz, ranges = ranges)
    }

    override suspend fun surahLastPage(surah: Int): Int = dao.surahLastPage(surah)

    override suspend fun pageVerses(page: Int, edition: MushafEdition): List<Verse> =
        dao.pageVerses(page).map(VerseEntity::toVerse)

    override suspend fun hizbQuarterStarts(page: Int, edition: MushafEdition): List<Verse> =
        dao.hizbQuarterStarts(page).map(VerseEntity::toVerse)
}

private fun PageLineEntity.toPageLine(pageWords: List<WordWithVerse>): PageLine {
    val first = firstWord
    val last = lastWord
    return when (type) {
        "surah_name" -> PageLine.SurahName(number = line, surah = surah)

        "basmala" -> PageLine.Basmala(number = line, surah = surah)

        "verse" -> PageLine.Verses(
            number = line,
            surah = surah,
            centered = centered,
            words = if (first == null || last == null) {
                emptyList()
            } else {
                pageWords.filter { it.id in first..last }.map(WordWithVerse::toWord)
            },
        )

        else -> error("unknown line type $type")
    }
}

private fun WordWithVerse.toWord() = Word(
    id = id,
    verse = VerseKey(surah, ayah),
    position = position,
    glyph = glyph,
    isVerseEnd = isVerseEnd,
)

internal fun VerseEntity.toVerse() = Verse(
    key = VerseKey(surah, ayah),
    page = page,
    juz = juz,
    hizbQuarter = hizbQuarter,
    textUthmani = textUthmani,
)

private fun SurahEntity.toSurah() = Surah(
    number = number,
    nameArabic = nameAr,
    nameEnglish = nameEn,
    meaning = meaning,
    verseCount = verseCount,
    revelation = Revelation.valueOf(revelation),
    firstPage = firstPage,
)
