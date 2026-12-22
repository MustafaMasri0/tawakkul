package com.tawakkul.core.quran

import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseTranslation

interface TranslationRepository {
    suspend fun translations(first: VerseKey, last: VerseKey, language: String): Map<VerseKey, VerseTranslation>
}
