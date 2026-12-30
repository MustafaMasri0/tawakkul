package com.tawakkul.core.data

import kotlinx.coroutines.flow.Flow

interface FavoriteDhikrRepository {
    val favorites: Flow<List<Int>>

    suspend fun add(dhikr: Int)

    suspend fun remove(dhikr: Int)
}
