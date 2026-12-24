package com.tawakkul.core.audio

import androidx.annotation.StringRes
import com.tawakkul.core.model.VerseKey
import java.util.Locale

enum class Recitation(@StringRes val reciter: Int, @StringRes val style: Int, internal val folder: String) {
    Alafasy(R.string.audio_reciter_alafasy, R.string.audio_style_murattal, "Alafasy_128kbps"),
}

internal fun Recitation.addressOf(verse: VerseKey): String =
    "$AUDIO_HOST/$folder/${"%03d%03d".format(Locale.ROOT, verse.surah, verse.ayah)}.mp3"

private const val AUDIO_HOST = "https://mirrors.quranicaudio.com/everyayah"
