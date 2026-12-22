package com.tawakkul.feature.contentssearch.recents

import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.quran.QuranRepository
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class RecentPlaceCard(
    val surah: Surah,
    val verse: VerseKey,
    val page: Int,
    val juz: Int,
    val left: Instant,
    val isReadingPosition: Boolean = false,
)

internal fun RecentPlaceCard.jump() = ReaderRoute(verse = verse)

internal fun RecentPlaceRepository.cards(
    quran: QuranRepository,
    edition: MushafEdition,
    readingPosition: Flow<VerseKey?>,
): Flow<List<RecentPlaceCard>> = combine(places(edition), readingPosition) { places, position ->
    val surahs = quran.surahs()
    places.mapNotNull { place ->
        quran.verse(place.verse, edition)?.let { verse ->
            RecentPlaceCard(
                surah = surahs[place.verse.surah - 1],
                verse = place.verse,
                page = verse.page,
                juz = verse.juz,
                left = place.left,
                isReadingPosition = place.verse == position,
            )
        }
    }.distinctBy(RecentPlaceCard::page)
}
