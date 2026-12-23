package com.tawakkul.core.data

import com.tawakkul.core.database.dao.RecentPlaceDao
import com.tawakkul.core.database.model.RecentPlaceEntity
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.RecentPlace
import com.tawakkul.core.model.VerseKey
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineRecentPlaceRepository @Inject constructor(
    private val dao: RecentPlaceDao,
    private val clock: Clock,
) : RecentPlaceRepository {
    override fun places(edition: MushafEdition): Flow<List<RecentPlace>> = dao.observe(edition.id).map { entities ->
        entities.map { RecentPlace(VerseKey(it.surah, it.ayah), Instant.ofEpochMilli(it.leftAt)) }
    }

    override suspend fun add(verse: VerseKey, edition: MushafEdition) {
        saveIfPossible(TAG) {
            dao.add(RecentPlaceEntity(edition.id, verse.surah, verse.ayah, leftAt = clock.millis()), keep = KEPT)
        }
    }

    private companion object {
        const val KEPT = 5
        const val TAG = "RecentPlaces"
    }
}
