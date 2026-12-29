package com.tawakkul.core.data

import com.tawakkul.core.model.OwnDhikr
import kotlinx.coroutines.flow.Flow

interface OwnDhikrRepository {
    val dhikr: Flow<List<OwnDhikr>>

    suspend fun add(text: String, target: Int?): Boolean

    suspend fun edit(id: Int, text: String, target: Int?): Boolean

    suspend fun say(id: Int)

    suspend fun setTimes(id: Int, times: Int)

    suspend fun delete(id: Int)
}
