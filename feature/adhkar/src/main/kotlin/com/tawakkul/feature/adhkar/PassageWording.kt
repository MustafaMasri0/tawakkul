package com.tawakkul.feature.adhkar

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import com.tawakkul.core.designsystem.component.formatNumber
import com.tawakkul.core.quran.surahName
import java.util.Locale

@Composable
internal fun passageWording() = PassageWording(LocalResources.current, LocalConfiguration.current.locales[0])

internal class PassageWording(private val resources: Resources, private val locale: Locale) {
    fun reference(passage: Passage): String {
        val (surah, first, last) = passage.range
        val ayahs = if (first == last) {
            number(first)
        } else {
            resources.getString(R.string.adhkar_ayah_range, number(first), number(last))
        }
        val name = surahName(passage.surah, locale)
        return resources.getString(R.string.adhkar_verse_reference, name, number(surah), ayahs)
    }

    fun meaning(passage: Passage): String? = passage.translation?.let {
        if (passage.part.isPartial) resources.getString(R.string.adhkar_in_full, reference(passage), it) else it
    }

    private fun number(value: Int) = formatNumber(value, locale)
}
