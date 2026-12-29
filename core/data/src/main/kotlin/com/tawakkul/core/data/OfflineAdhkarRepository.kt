package com.tawakkul.core.data

import com.tawakkul.core.database.dao.AdhkarDao
import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.database.model.ChapterRow
import com.tawakkul.core.database.model.DhikrEntity
import com.tawakkul.core.database.model.DhikrPartEntity
import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.AdhkarMatches
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrCount
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.TranslationSearchText
import com.tawakkul.core.model.VerseRange
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class OfflineAdhkarRepository @Inject constructor(
    private val dao: AdhkarDao,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
) : AdhkarRepository {
    override suspend fun chapters(): List<AdhkarChapter> = dao.chapters().map(ChapterRow::toChapter)

    override suspend fun chapter(number: Int): List<Dhikr> = dao.chapterDhikr(number).withParts()

    override suspend fun set(set: AdhkarSet): List<SetDhikr> {
        val entries = dao.setDhikr(set.name)
        return dhikr(entries.map { it.dhikr }).zip(entries) { dhikr, entry ->
            val prayers = entry.prayers?.split(',')?.map(Prayer::valueOf)
            if (prayers == null) SetDhikr(dhikr) else SetDhikr(dhikr, prayers.toSet())
        }
    }

    override suspend fun dhikr(ids: List<Int>): List<Dhikr> {
        val found = dao.dhikr(ids).withParts().associateBy(Dhikr::id)
        return ids.mapNotNull(found::get)
    }

    override suspend fun search(query: String): AdhkarMatches = withContext(dispatcher) {
        val search = SearchQuery(TranslationSearchText.words(query))
        if (search.isEmpty) return@withContext AdhkarMatches()
        search.matchesAmong(chapters(), dao.matchingDhikr(search.matchExpression).withParts())
    }

    private suspend fun List<DhikrEntity>.withParts(): List<Dhikr> {
        val parts = dao.parts(map(DhikrEntity::id)).groupBy(DhikrPartEntity::dhikr)
        return map { it.toDhikr(parts.getValue(it.id)) }
    }
}

private fun ChapterRow.toChapter() = AdhkarChapter(
    number = chapter.number,
    title = BookText(chapter.titleAr, chapter.titleEn),
    isCounted = isCounted,
)

private fun DhikrEntity.toDhikr(parts: List<DhikrPartEntity>) = Dhikr(
    id = id,
    chapter = chapter,
    parts = parts.map(DhikrPartEntity::toPart),
    count = count?.let { DhikrCount(full = it, enough = enough ?: it, isSharedForTheDay = isSharedForTheDay) },
    source = BookText(sourceAr, sourceEn),
    virtue = bookText(virtueAr, virtueEn),
    explanation = bookText(explanationAr, explanationEn),
)

private fun DhikrPartEntity.toPart(): DhikrPart {
    val arabic = words
    val surah = surah
    val firstAyah = firstAyah
    val lastAyah = lastAyah
    return when {
        arabic != null -> DhikrPart.Words(arabic, transliteration, translation)

        surah != null && firstAyah != null && lastAyah != null ->
            DhikrPart.Verses(VerseRange(surah, firstAyah, lastAyah), firstWord, lastWord)

        else -> DhikrPart.Note(checkNotNull(bookText(noteAr, noteEn)) { "dhikr $dhikr has an empty part $position" })
    }
}

private fun bookText(arabic: String?, english: String?): BookText? =
    if (arabic == null || english == null) null else BookText(arabic, english)
