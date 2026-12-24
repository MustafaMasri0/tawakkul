package com.tawakkul.feature.contentssearch.contents

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.model.Surah
import com.tawakkul.core.quran.MadaniV1Fonts

@Composable
internal fun SurahNameGlyph(surah: Surah, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val family = remember(assets) { MadaniV1Fonts.surahNamesFontFamily(assets) }
    Text(
        text = MadaniV1Fonts.surahNameGlyph(surah.number),
        modifier = modifier.semantics { contentDescription = surah.nameArabic },
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = family),
    )
}
