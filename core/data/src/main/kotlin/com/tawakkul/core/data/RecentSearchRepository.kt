package com.tawakkul.core.data

import kotlinx.coroutines.flow.Flow

interface RecentSearchRepository {
    val searches: Flow<List<String>>

    suspend fun add(query: String)

    suspend fun remove(query: String)

    suspend fun clear()
}
