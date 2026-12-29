package com.tawakkul.core.data

import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.DailyAdhkar
import com.tawakkul.core.model.Dhikr
import kotlinx.coroutines.flow.Flow

interface AdhkarProgressRepository {
    val daily: Flow<DailyAdhkar>

    suspend fun say(set: AdhkarSet, dhikr: Dhikr)

    suspend fun moveTo(set: AdhkarSet, dhikr: Dhikr)

    suspend fun markDone(set: AdhkarSet, isDone: Boolean)
}
