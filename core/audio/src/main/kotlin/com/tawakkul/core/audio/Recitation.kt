package com.tawakkul.core.audio

import androidx.annotation.StringRes
import com.tawakkul.core.model.VerseKey
import java.util.Locale

enum class RecitationStyle(@StringRes val label: Int) {
    Murattal(R.string.audio_style_murattal),
    Mujawwad(R.string.audio_style_mujawwad),
    Teaching(R.string.audio_style_teaching),
}

enum class Recitation(@StringRes val reciter: Int, val style: RecitationStyle, internal val folder: String) {
    Alafasy(R.string.audio_reciter_alafasy, RecitationStyle.Murattal, "Alafasy_128kbps"),
    Husary(R.string.audio_reciter_husary, RecitationStyle.Murattal, "Husary_128kbps"),
    HusaryTeaching(R.string.audio_reciter_husary, RecitationStyle.Teaching, "Husary_Muallim_128kbps"),
    AbdulBasitMujawwad(R.string.audio_reciter_abdul_basit, RecitationStyle.Mujawwad, "Abdul_Basit_Mujawwad_128kbps"),
    AbdulBasit(R.string.audio_reciter_abdul_basit, RecitationStyle.Murattal, "Abdul_Basit_Murattal_192kbps"),
    Minshawi(R.string.audio_reciter_minshawi, RecitationStyle.Murattal, "Minshawy_Murattal_128kbps"),
    Ghamdi(R.string.audio_reciter_ghamdi, RecitationStyle.Murattal, "Ghamadi_40kbps"),
    Muaiqly(R.string.audio_reciter_muaiqly, RecitationStyle.Murattal, "Maher_AlMuaiqly_64kbps"),
    Shuraim(R.string.audio_reciter_shuraim, RecitationStyle.Murattal, "Saood_ash-Shuraym_128kbps"),
    Shatri(R.string.audio_reciter_shatri, RecitationStyle.Murattal, "Abu_Bakr_Ash-Shaatree_128kbps"),
    Rifai(R.string.audio_reciter_rifai, RecitationStyle.Murattal, "Hani_Rifai_192kbps"),
}

internal fun Recitation.addressOf(verse: VerseKey): String =
    "$AUDIO_HOST/$folder/${"%03d%03d".format(Locale.ROOT, verse.surah, verse.ayah)}.mp3"

internal fun VerseKey.opensWithBasmala() = ayah == 1 && surah !in SurahsWithoutBasmala

internal val Basmala = VerseKey(1, 1)
private val SurahsWithoutBasmala = setOf(1, 9)
private const val AUDIO_HOST = "https://mirrors.quranicaudio.com/everyayah"
