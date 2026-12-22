package com.tawakkul.core.quran

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import com.tawakkul.core.designsystem.component.isArabic
import com.tawakkul.core.model.Surah
import java.util.Locale

fun surahName(surah: Surah, locale: Locale): String = if (locale.isArabic) surah.nameArabic else surah.nameEnglish

@Composable
@ReadOnlyComposable
fun surahName(surah: Surah): String = surahName(surah, LocalConfiguration.current.locales[0])
