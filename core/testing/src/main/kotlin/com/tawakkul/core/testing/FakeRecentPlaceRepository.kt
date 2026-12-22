package com.tawakkul.core.testing

import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.RecentPlace
import com.tawakkul.core.model.VerseKey
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeRecentPlaceRepository(places: List<RecentPlace> = emptyList(), var now: Instant = Instant.EPOCH) :
    RecentPlaceRepository {
    val saved = MutableStateFlow(places)

    override fun places(edition: MushafEdition): Flow<List<RecentPlace>> = saved

    override suspend fun add(verse: VerseKey, edition: MushafEdition) {
        saved.update { current -> listOf(RecentPlace(verse, now)) + current.filterNot { it.verse == verse } }
    }
}
