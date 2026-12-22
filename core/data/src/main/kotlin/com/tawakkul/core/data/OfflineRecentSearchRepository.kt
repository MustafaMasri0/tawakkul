package com.tawakkul.core.data

import android.database.sqlite.SQLiteException
import android.util.Log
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
        try {
            dao.add(RecentSearchEntity(trimmed), keep = KEPT)
        } catch (error: SQLiteException) {
            Log.w(TAG, "Recent search not saved", error)
        }
    }

    override suspend fun remove(query: String) = dao.delete(query)

    override suspend fun clear() = dao.clear()

    private companion object {
        const val KEPT = 10
        const val TAG = "RecentSearches"
    }
}
