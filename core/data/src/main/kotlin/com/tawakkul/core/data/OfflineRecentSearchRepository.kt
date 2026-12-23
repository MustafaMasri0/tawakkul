package com.tawakkul.core.data

import com.tawakkul.core.database.dao.RecentSearchDao
import com.tawakkul.core.database.model.RecentSearchEntity
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class OfflineRecentSearchRepository @Inject constructor(private val dao: RecentSearchDao) :
    RecentSearchRepository {
    override val searches: Flow<List<String>> = dao.observe()

    override suspend fun add(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        saveIfPossible(TAG) { dao.add(RecentSearchEntity(trimmed), keep = KEPT) }
    }

    override suspend fun remove(query: String) = saveIfPossible(TAG) { dao.delete(query) }

    override suspend fun clear() = saveIfPossible(TAG) { dao.clear() }

    private companion object {
        const val KEPT = 10
        const val TAG = "RecentSearches"
    }
}
