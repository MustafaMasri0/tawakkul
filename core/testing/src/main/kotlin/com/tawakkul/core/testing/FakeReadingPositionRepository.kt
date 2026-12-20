package com.tawakkul.core.testing

import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeReadingPositionRepository(position: VerseKey? = null) : ReadingPositionRepository {
    val saved = MutableStateFlow(position)

    override fun position(edition: MushafEdition): Flow<VerseKey?> = saved

    override suspend fun save(verse: VerseKey, edition: MushafEdition) {
        saved.value = verse
    }
}
