package com.tawakkul.core.quran

import com.tawakkul.core.database.InstalledTranslations
import com.tawakkul.core.database.dao.QuranDao
import com.tawakkul.core.database.model.TranslationEntryEntity
import com.tawakkul.core.database.model.VerseEntity
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.model.VerseTranslation
import javax.inject.Inject

class OfflineTranslationRepository @Inject constructor(
    private val quran: QuranDao,
    private val installed: InstalledTranslations,
) : TranslationRepository {
    override suspend fun translations(
        first: VerseKey,
        last: VerseKey,
        language: String,
    ): Map<VerseKey, VerseTranslation> {
        val firstId = checkNotNull(quran.verse(first.surah, first.ayah)).id
        val lastId = checkNotNull(quran.verse(last.surah, last.ayah)).id
        val entries = installed.dao(language)?.entries(firstId, lastId).orEmpty()
        return quran.verses(firstId, lastId).mapNotNull { verse ->
            entries.firstOrNull { verse.id in it.fromVerse..it.toVerse }?.let { entry ->
                VerseKey(verse.surah, verse.ayah) to VerseTranslation(entry.versesFrom(verse), plainText(entry.text))
            }
        }.toMap()
    }
}

internal fun TranslationEntryEntity.versesFrom(verse: VerseEntity) = VerseRange(
    surah = verse.surah,
    firstAyah = verse.ayah - (verse.id - fromVerse),
    lastAyah = verse.ayah + (toVerse - verse.id),
)

internal fun plainText(text: String): String {
    val paragraphs = Paragraph.findAll(text).map { it.groupValues[1] }.toList()
    if (paragraphs.isEmpty()) return text
    return paragraphs
        .filterNot { it.startsWith(SURAH_INTRODUCTION_BULLET) }
        .joinToString("\n\n") { Tag.replace(it, "").trim() }
}

private val Paragraph = Regex("<p>(.*?)</p>", RegexOption.DOT_MATCHES_ALL)
private val Tag = Regex("<[^>]+>")
private const val SURAH_INTRODUCTION_BULLET = "•"
