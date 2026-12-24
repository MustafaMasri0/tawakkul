package com.tawakkul.core.audio.download

import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeRecitationDownloads
import com.tawakkul.core.testing.FakeRecitationPlayer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineHelpTest {
    private val player = FakeRecitationPlayer()
    private val network = FakeNetworkMonitor(Connection.Offline)
    private val downloads = FakeRecitationDownloads()
    private val help = OfflineHelp(player, network, downloads)

    @Test
    fun offersADownloadWhenNothingIsSaved() = runTest {
        waitAt(VerseKey(2, 5))

        assertEquals(offer(requested = false), help.offer.first())

        downloads.download(Recitation.Alafasy, listOf(2))
        assertEquals(offer(requested = true), help.offer.first())
    }

    @Test
    fun offersAReciterWhoIsSaved() = runTest {
        downloads.save(Recitation.Minshawi, 2)
        downloads.save(Recitation.Husary, 3)
        waitAt(VerseKey(2, 5))

        assertEquals(OfflineOffer.Listen(Recitation.Minshawi), help.offer.first())
    }

    @Test
    fun prefersAnotherStyleOfTheSameReciter() = runTest {
        downloads.save(Recitation.Husary, 2)
        downloads.save(Recitation.AbdulBasit, 2)
        player.playback.value = FakeRecitationPlayer
            .playbackOf(VerseKey(2, 5), last = 6, recitation = Recitation.AbdulBasitMujawwad)
            .copy(status = PlaybackStatus.Waiting)

        assertEquals(OfflineOffer.Listen(Recitation.AbdulBasit), help.offer.first())
    }

    @Test
    fun staysQuietWhileTheRecitationPlaysOrTheConnectionIsOnlySlow() = runTest {
        assertNull(help.offer.first())
        waitAt(VerseKey(2, 5))

        player.setStatus(PlaybackStatus.Playing)
        assertNull(help.offer.first())

        player.setStatus(PlaybackStatus.Waiting)
        network.connection.value = Connection.Unlimited
        assertNull(help.offer.first())
    }

    private fun waitAt(verse: VerseKey) {
        player.play(verse)
        player.setStatus(PlaybackStatus.Waiting)
    }

    private fun offer(requested: Boolean) =
        OfflineOffer.Download(Recitation.Alafasy, VerseKey(2, 5), requested)
}
