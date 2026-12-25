package com.tawakkul.core.alarms.adhan

import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer

@Suppress("MagicNumber")
enum class AdhanRecording(
    internal val addresses: List<String>,
    internal val fileName: String,
    val bytes: Long,
    internal val takbir: LongRange,
    internal val adhan: List<LongRange>,
) {
    Alafasy(
        addresses = listOf("https://audio.islamweb.net/audio/download/206930", "$ALAFASY_COPIES/074-1_-.mp3"),
        fileName = "alafasy.mp3",
        bytes = 1_995_676,
        takbir = 0L..17_500L,
        adhan = listOf(0L..235_000L),
    ),
    AlafasyFajr(
        addresses = listOf("https://audio.islamweb.net/audio/download/206932", "$ALAFASY_COPIES/038-1.mp3"),
        fileName = "alafasy-fajr.mp3",
        bytes = 1_567_897,
        takbir = 0L..19_600L,
        adhan = listOf(0L..182_000L),
    ),
    AliMulla(
        addresses = listOf(ALI_MULLA),
        fileName = ALI_MULLA_FILE,
        bytes = ALI_MULLA_BYTES,
        takbir = 2_050L..18_600L,
        adhan = listOf(2_050L..181_050L, 220_750L..249_050L),
    ),
    AliMullaFajr(
        addresses = listOf(ALI_MULLA),
        fileName = ALI_MULLA_FILE,
        bytes = ALI_MULLA_BYTES,
        takbir = 2_050L..18_600L,
        adhan = listOf(2_050L..249_050L),
    ),
    ;

    internal fun parts(takbirOnly: Boolean): List<LongRange> = if (takbirOnly) listOf(takbir) else adhan

    companion object {
        fun of(muezzin: Muezzin, prayer: Prayer): AdhanRecording = when (muezzin) {
            Muezzin.Alafasy -> if (prayer == Prayer.Fajr) AlafasyFajr else Alafasy
            Muezzin.AliMulla -> if (prayer == Prayer.Fajr) AliMullaFajr else AliMulla
        }
    }
}

private const val ALAFASY_COPIES =
    "https://archive.org/download/90---azan---90---azan--many----sound----mp3---alazan"
private const val ALI_MULLA =
    "https://archive.org/download/FajrAzan/20thNov2009MakkahFajrAzanBySheikhAliAhmedMullah_512kb.mp4"
private const val ALI_MULLA_FILE = "ali-mulla.mp4"
private const val ALI_MULLA_BYTES = 18_103_748L
