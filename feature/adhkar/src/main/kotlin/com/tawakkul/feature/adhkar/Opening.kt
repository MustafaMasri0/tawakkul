package com.tawakkul.feature.adhkar

import androidx.compose.runtime.Composable
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Surah
import com.tawakkul.core.quran.surahName

@Composable
internal fun opening(dhikr: Dhikr, surahs: List<Surah>): String {
    val verses = dhikr.parts.indexOfFirst { it is DhikrPart.Verses }
    val surah = (dhikr.parts.getOrNull(verses) as? DhikrPart.Verses)?.let { part ->
        surahs.find { it.number == part.range.surah }
    }
    val words = dhikr.parts.drop(verses + 1).firstNotNullOfOrNull { it as? DhikrPart.Words }
    val note = dhikr.parts.firstNotNullOfOrNull { it as? DhikrPart.Note }
    return when {
        words != null -> words.translation?.takeUnless { isArabicUi() } ?: words.arabic
        surah != null -> surahName(surah)
        else -> note?.text?.inUiLanguage().orEmpty()
    }
}
