package com.tawakkul.core.audio.download

import com.tawakkul.core.audio.Recitation
import kotlinx.coroutines.flow.Flow

interface RecitationDownloads {
    val downloads: Flow<Downloads>

    fun download(recitation: Recitation, surahs: Collection<Int>)

    fun downloadNow(recitation: Recitation, surahs: Collection<Int>)

    fun remove(recitation: Recitation, surahs: Collection<Int>)
}

data class SurahRecitation(val recitation: Recitation, val surah: Int)

data class SurahDownload(val savedBytes: Long, val size: Long, val status: DownloadStatus) {
    val fraction: Float get() = if (size == 0L) 0f else (savedBytes.toFloat() / size).coerceIn(0f, 1f)
}

enum class DownloadStatus {
    Saved,
    Downloading,
    Queued,
    WaitingForWifi,
    WaitingForInternet,
    NoSpace,
    Failed,
}

data class Downloads(val surahs: Map<SurahRecitation, SurahDownload> = emptyMap()) {
    val bytes: Long get() = surahs.values.sumOf { it.savedBytes }

    val active: Map.Entry<SurahRecitation, SurahDownload>?
        get() = surahs.entries.firstOrNull { it.value.status == DownloadStatus.Downloading }

    operator fun get(recitation: Recitation, surah: Int): SurahDownload? = surahs[SurahRecitation(recitation, surah)]

    fun of(recitation: Recitation): Map<Int, SurahDownload> =
        surahs.filterKeys { it.recitation == recitation }.mapKeys { it.key.surah }

    fun isSaved(recitation: Recitation, surah: Int): Boolean = this[recitation, surah]?.status == DownloadStatus.Saved

    fun savedSurahs(recitation: Recitation): Int = of(recitation).values.count { it.status == DownloadStatus.Saved }
}
