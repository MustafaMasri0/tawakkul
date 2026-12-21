package com.tawakkul.core.quran

import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseMatch

interface QuranSearchRepository {
    suspend fun countMatches(query: String): Int

    suspend fun matches(query: String, offset: Int, limit: Int): List<VerseMatch>

    suspend fun verseAt(number: Int): Verse?
}
