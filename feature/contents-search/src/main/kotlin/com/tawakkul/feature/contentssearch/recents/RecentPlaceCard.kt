package com.tawakkul.feature.contentssearch.recents

import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.quran.QuranRepository
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class RecentPlaceCard(val surah: Surah, val verse: VerseKey, val page: Int, val juz: Int, val left: Instant)

internal fun RecentPlaceCard.jump() = ReaderRoute(verse = verse)

internal fun RecentPlaceRepository.cards(quran: QuranRepository, edition: MushafEdition): Flow<List<RecentPlaceCard>> =
    places(edition).map { places ->
        val surahs = quran.surahs()
        places.mapNotNull { place ->
            quran.verse(place.verse, edition)?.let { verse ->
                RecentPlaceCard(surahs[place.verse.surah - 1], place.verse, verse.page, verse.juz, place.left)
            }
        }.distinctBy(RecentPlaceCard::page)
    }
