package com.tawakkul.feature.adhkar

import androidx.compose.runtime.Composable
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Surah
import com.tawakkul.core.quran.surahName

@Composable
internal fun opening(dhikr: Dhikr, surahs: List<Surah>): String {
    val surah = dhikr.parts.firstNotNullOfOrNull { part ->
        (part as? DhikrPart.Verses)?.let { verses -> surahs.find { it.number == verses.range.surah } }
    }
    val words = dhikr.parts.firstNotNullOfOrNull { it as? DhikrPart.Words }
    val note = dhikr.parts.firstNotNullOfOrNull { it as? DhikrPart.Note }
    return when {
        surah != null -> surahName(surah)
        words != null -> words.translation?.takeUnless { isArabicUi() } ?: words.arabic
        else -> note?.text?.inUiLanguage().orEmpty()
    }
}
