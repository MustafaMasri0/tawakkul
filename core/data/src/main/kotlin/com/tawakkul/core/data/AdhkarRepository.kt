package com.tawakkul.core.data

import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.AdhkarMatches
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.SetDhikr

interface AdhkarRepository {
    suspend fun chapters(): List<AdhkarChapter>

    suspend fun chapter(number: Int): List<Dhikr>

    suspend fun set(set: AdhkarSet): List<SetDhikr>

    suspend fun dhikr(ids: List<Int>): List<Dhikr>

    suspend fun search(query: String): AdhkarMatches
}
