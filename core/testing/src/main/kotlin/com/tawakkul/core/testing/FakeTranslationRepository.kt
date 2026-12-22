package com.tawakkul.core.testing

import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.model.VerseTranslation
import com.tawakkul.core.quran.TranslationRepository

class FakeTranslationRepository : TranslationRepository {
    override suspend fun translations(
        first: VerseKey,
        last: VerseKey,
        language: String,
    ): Map<VerseKey, VerseTranslation> {
        val lastAyah = if (first.surah == last.surah) last.ayah else first.ayah
        return (first.ayah..lastAyah).associate { ayah ->
            val key = VerseKey(first.surah, ayah)
            key to VerseTranslation(VerseRange(first.surah, ayah, ayah), "$language $key")
        }
    }
}
