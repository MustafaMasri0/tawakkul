package com.tawakkul.core.quran

import com.tawakkul.core.model.VerseMatch

interface TranslationSearchRepository {
    suspend fun translationName(language: String): String

    suspend fun countMatches(query: String, language: String): Int

    suspend fun matches(query: String, language: String, offset: Int, limit: Int): List<VerseMatch>
}
