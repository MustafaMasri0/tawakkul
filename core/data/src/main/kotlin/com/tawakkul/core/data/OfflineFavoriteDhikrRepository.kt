package com.tawakkul.core.data

import com.tawakkul.core.database.dao.FavoriteDhikrDao
import com.tawakkul.core.database.model.FavoriteDhikrEntity
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class OfflineFavoriteDhikrRepository @Inject constructor(
    private val dao: FavoriteDhikrDao,
    private val clock: Clock,
) : FavoriteDhikrRepository {
    override val favorites: Flow<List<Int>> = dao.observe()

    override suspend fun add(dhikr: Int) =
        saveIfPossible(TAG) { dao.insert(FavoriteDhikrEntity(dhikr, savedAt = clock.millis())) }

    override suspend fun remove(dhikr: Int) = saveIfPossible(TAG) { dao.delete(dhikr) }

    private companion object {
        const val TAG = "FavoriteDhikr"
    }
}
