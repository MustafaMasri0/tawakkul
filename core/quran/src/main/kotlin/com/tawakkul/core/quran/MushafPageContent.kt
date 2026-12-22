package com.tawakkul.core.quran

import androidx.compose.runtime.Immutable
import com.tawakkul.core.model.HizbQuarter
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.VerseKey

@Immutable
data class MushafPageContent(
    val page: QuranPage,
    val surahName: String,
    val juz: Int,
    val hizb: Int,
    val verseTexts: Map<VerseKey, String>,
    val quarterStarts: Map<VerseKey, HizbQuarter>,
) {
    val number: Int get() = page.number
}
