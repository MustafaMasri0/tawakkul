package com.tawakkul.feature.contentssearch.contents

import com.tawakkul.core.model.HizbQuarter
import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard
import java.time.Instant

internal object ContentsFixtures {
    val surahs = listOf(
        Surah(1, "الفاتحة", "Al-Fatihah", "The Opener", 7, Revelation.Meccan, 1),
        Surah(2, "البقرة", "Al-Baqarah", "The Cow", 286, Revelation.Medinan, 2),
        Surah(3, "آل عمران", "Ali 'Imran", "Family of Imran", 200, Revelation.Medinan, 50),
        Surah(4, "النساء", "An-Nisa", "The Women", 176, Revelation.Medinan, 76),
        Surah(5, "المائدة", "Al-Ma'idah", "The Table Spread", 120, Revelation.Medinan, 106),
        Surah(6, "الأنعام", "Al-An'am", "The Cattle", 165, Revelation.Meccan, 128),
        Surah(7, "الأعراف", "Al-A'raf", "The Heights", 206, Revelation.Meccan, 151),
        Surah(8, "الأنفال", "Al-Anfal", "The Spoils of War", 75, Revelation.Medinan, 177),
        Surah(9, "التوبة", "At-Tawbah", "The Repentance", 129, Revelation.Medinan, 187),
    )

    private val quarterStarts = listOf(
        Triple(VerseKey(1, 1), 1, 1), Triple(VerseKey(2, 26), 5, 2), Triple(VerseKey(2, 44), 7, 3),
        Triple(VerseKey(2, 60), 9, 4), Triple(VerseKey(2, 75), 11, 5), Triple(VerseKey(2, 92), 14, 6),
        Triple(VerseKey(2, 106), 17, 7), Triple(VerseKey(2, 124), 19, 8), Triple(VerseKey(2, 142), 22, 9),
        Triple(VerseKey(2, 158), 24, 10), Triple(VerseKey(2, 177), 27, 11), Triple(VerseKey(2, 189), 29, 12),
        Triple(VerseKey(2, 203), 32, 13), Triple(VerseKey(2, 219), 34, 14), Triple(VerseKey(2, 233), 37, 15),
        Triple(VerseKey(2, 243), 39, 16), Triple(VerseKey(2, 253), 42, 17), Triple(VerseKey(2, 263), 44, 18),
        Triple(VerseKey(2, 272), 46, 19), Triple(VerseKey(2, 283), 49, 20), Triple(VerseKey(3, 15), 51, 21),
        Triple(VerseKey(3, 33), 54, 22), Triple(VerseKey(3, 52), 56, 23), Triple(VerseKey(3, 75), 59, 24),
        Triple(VerseKey(3, 93), 62, 25), Triple(VerseKey(3, 113), 64, 26), Triple(VerseKey(3, 133), 67, 27),
        Triple(VerseKey(3, 153), 69, 28), Triple(VerseKey(3, 171), 72, 29), Triple(VerseKey(3, 186), 74, 30),
        Triple(VerseKey(4, 1), 77, 31), Triple(VerseKey(4, 12), 79, 32),
    )

    val juzs = quarterStarts
        .map { (start, page, number) -> HizbQuarter(number, start, page) }
        .chunked(HizbQuarter.PER_JUZ)
        .mapIndexed { index, quarters -> Juz(index + 1, quarters.first().start, quarters.first().page, quarters) }

    val verses = listOf(
        Verse(VerseKey(1, 1), page = 1, juz = 1, hizbQuarter = 1, textUthmani = ""),
        Verse(VerseKey(2, 1), page = 2, juz = 1, hizbQuarter = 1, textUthmani = ""),
        Verse(VerseKey(2, 255), page = 42, juz = 3, hizbQuarter = 17, textUthmani = ""),
        Verse(VerseKey(2, 256), page = 42, juz = 3, hizbQuarter = 17, textUthmani = ""),
        Verse(VerseKey(2, 286), page = 49, juz = 3, hizbQuarter = 20, textUthmani = ""),
    )

    val pageSummaries = listOf(
        PageSummary(page = 2, juz = 1, ranges = listOf(VerseRange(2, 1, 5))),
        PageSummary(page = 42, juz = 3, ranges = listOf(VerseRange(2, 253, 256))),
        PageSummary(page = 43, juz = 3, ranges = listOf(VerseRange(2, 257, 259))),
        PageSummary(page = 49, juz = 3, ranges = listOf(VerseRange(2, 283, 286))),
        PageSummary(page = 1, juz = 1, ranges = listOf(VerseRange(1, 1, 7))),
        PageSummary(
            page = 604,
            juz = 30,
            ranges = listOf(VerseRange(112, 1, 4), VerseRange(113, 1, 5), VerseRange(114, 1, 6)),
        ),
    )

    fun recentPlaces(now: Instant) = listOf(
        RecentPlaceCard(
            surah = surahs[1],
            verse = VerseKey(2, 142),
            page = 22,
            juz = 2,
            left = now.minusSeconds(180),
            isReadingPosition = true,
        ),
        RecentPlaceCard(surahs[6], VerseKey(7, 88), page = 162, juz = 9, left = now.minusSeconds(7_200)),
        RecentPlaceCard(surahs[2], VerseKey(3, 33), page = 54, juz = 3, left = now.minusSeconds(200_000)),
    )

    fun repository() = FakeQuranRepository(
        surahs = surahs,
        verses = verses,
        juzs = juzs,
        pageSummaries = pageSummaries,
    )
}
