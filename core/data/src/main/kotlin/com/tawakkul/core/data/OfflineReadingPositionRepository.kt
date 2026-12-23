package com.tawakkul.core.data

import com.tawakkul.core.database.dao.ReadingPositionDao
import com.tawakkul.core.database.model.ReadingPositionEntity
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.VerseKey
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineReadingPositionRepository @Inject constructor(private val dao: ReadingPositionDao) :
    ReadingPositionRepository {
    override fun position(edition: MushafEdition): Flow<VerseKey?> =
        dao.observe(edition.id).map { entity -> entity?.let { VerseKey(it.surah, it.ayah) } }

    override suspend fun save(verse: VerseKey, edition: MushafEdition) {
        saveIfPossible(TAG) {
            dao.save(ReadingPositionEntity(edition = edition.id, surah = verse.surah, ayah = verse.ayah))
        }
    }

    private companion object {
        const val TAG = "ReadingPosition"
    }
}
