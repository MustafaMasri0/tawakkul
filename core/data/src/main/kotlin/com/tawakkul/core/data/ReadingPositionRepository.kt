package com.tawakkul.core.data

import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.flow.Flow

interface ReadingPositionRepository {
    fun position(edition: MushafEdition = MushafEdition.MadaniV1): Flow<VerseKey?>

    suspend fun save(verse: VerseKey, edition: MushafEdition = MushafEdition.MadaniV1)
}
