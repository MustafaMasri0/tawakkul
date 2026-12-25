package com.tawakkul.core.testing

import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.Downloads
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.audio.download.SurahRecitation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeRecitationDownloads(saved: Map<SurahRecitation, SurahDownload> = emptyMap()) : RecitationDownloads {
    override val downloads = MutableStateFlow(Downloads(saved))

    override fun download(recitation: Recitation, surahs: Collection<Int>) =
        surahs.forEach { set(recitation, it, DownloadStatus.WaitingForWifi) }

    override fun downloadNow(recitation: Recitation, surahs: Collection<Int>) =
        surahs.forEach { set(recitation, it, DownloadStatus.Downloading) }

    override fun remove(recitation: Recitation, surahs: Collection<Int>) = downloads.update { all ->
        all.copy(surahs = all.surahs - surahs.map { SurahRecitation(recitation, it) }.toSet())
    }

    fun save(recitation: Recitation, vararg surahs: Int) =
        surahs.forEach { set(recitation, it, DownloadStatus.Saved, savedBytes = SIZE) }

    fun set(recitation: Recitation, surah: Int, status: DownloadStatus, savedBytes: Long = 0L) =
        downloads.update { all ->
            all.copy(
                surahs = all.surahs + (SurahRecitation(recitation, surah) to SurahDownload(savedBytes, SIZE, status)),
            )
        }

    companion object {
        const val SIZE = 1_000_000L
    }
}
