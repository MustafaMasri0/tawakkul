package com.tawakkul.core.audio

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.designsystem.component.formatNumber
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.surahName
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal class Passages @Inject constructor(
    @ApplicationContext private val context: Context,
    private val quran: QuranRepository,
    private val durations: VerseDurations,
) {
    suspend fun passage(from: VerseKey, to: VerseKey?, recitation: Recitation = Recitation.Alafasy): RecitedPassage {
        val lengths = durations.of(recitation)
        val surah = lengths[from.surah - 1]
        val basmala = RecitedPart(from, lengths.first().first(), basmala = true)
        val verses = (from.ayah..(to?.ayah ?: surah.size)).map { ayah ->
            RecitedPart(VerseKey(from.surah, ayah), surah[ayah - 1])
        }
        return RecitedPassage(recitation, listOfNotNull(basmala.takeIf { from.opensWithBasmala() }) + verses)
    }

    suspend fun mediaItems(passage: RecitedPassage): Map<RecitedPart, MediaItem> {
        val localized = ContextCompat.getContextForLanguage(context)
        val locale = localized.resources.configuration.locales[0]
        val number = passage.parts.first().verse.surah
        val name = surahName(quran.surahs().first { it.number == number }, locale)
        val reciter = localized.getString(passage.recitation.reciter)
        return passage.parts.associateWith { part ->
            val title = localized.getString(R.string.audio_verse_title, name, formatNumber(part.verse.ayah, locale))
            MediaItem.Builder()
                .setMediaId(if (part.basmala) "basmala" else part.verse.toString())
                .setUri(passage.recitation.addressOf(if (part.basmala) Basmala else part.verse))
                .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(reciter).build())
                .build()
        }
    }
}

private fun VerseKey.opensWithBasmala() = ayah == 1 && surah !in SurahsWithoutBasmala

private val Basmala = VerseKey(1, 1)
private val SurahsWithoutBasmala = setOf(1, 9)
