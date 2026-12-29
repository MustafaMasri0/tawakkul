package com.tawakkul.feature.adhkar

import androidx.compose.runtime.Composable
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Surah
import com.tawakkul.core.quran.surahName

@Composable
internal fun opening(dhikr: Dhikr, surahs: List<Surah>): String {
    val verses = dhikr.parts.filterIsInstance<DhikrPart.Verses>()
    val words = dhikr.parts.filterIsInstance<DhikrPart.Words>().let { words ->
        if (verses.isEmpty()) words.firstOrNull() else words.maxByOrNull { it.arabic.length }
    }
    val surah = verses.firstNotNullOfOrNull { part -> surahs.find { it.number == part.range.surah } }
    val note = dhikr.parts.firstNotNullOfOrNull { it as? DhikrPart.Note }
    return when {
        surah != null && verses.any { !it.isPartial } -> surahName(surah)
        words != null -> words.translation?.takeUnless { isArabicUi() } ?: words.arabic
        surah != null -> surahName(surah)
        else -> note?.text?.inUiLanguage().orEmpty()
    }
}
