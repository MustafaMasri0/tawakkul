package com.tawakkul.core.data

import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.RecentPlace
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.flow.Flow

interface RecentPlaceRepository {
    fun places(edition: MushafEdition = MushafEdition.MadaniV1): Flow<List<RecentPlace>>

    suspend fun add(verse: VerseKey, edition: MushafEdition = MushafEdition.MadaniV1)
}
