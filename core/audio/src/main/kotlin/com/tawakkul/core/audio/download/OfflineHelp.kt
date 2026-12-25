package com.tawakkul.core.audio.download

import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.model.VerseKey
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

class OfflineHelp @Inject constructor(
    player: RecitationPlayer,
    network: NetworkMonitor,
    downloads: RecitationDownloads,
) {
    val offer: Flow<OfflineOffer?> = combine(
        player.playback,
        network.connection,
        downloads.downloads,
    ) { playback, connection, saved ->
        playback
            ?.takeIf { it.status == PlaybackStatus.Waiting && connection == Connection.Offline }
            ?.let { offerFor(it, saved) }
    }.distinctUntilChanged()

    private fun offerFor(playback: Playback, saved: Downloads): OfflineOffer? {
        val chosen = playback.passage.recitation
        val surah = playback.verse.surah
        val downloaded = Recitation.entries.filter { saved.isSaved(it, surah) }
        return when {
            chosen in downloaded -> null

            downloaded.isNotEmpty() -> OfflineOffer.Listen(
                recitation = downloaded.firstOrNull { it.reciter == chosen.reciter } ?: downloaded.first(),
                insteadOf = SurahRecitation(chosen, surah),
            )

            else -> OfflineOffer.Download(chosen, playback.verse, requested = saved[chosen, surah] != null)
        }
    }
}

sealed interface OfflineOffer {
    data class Listen(val recitation: Recitation, val insteadOf: SurahRecitation) : OfflineOffer

    data class Download(val recitation: Recitation, val verse: VerseKey, val requested: Boolean) : OfflineOffer
}
