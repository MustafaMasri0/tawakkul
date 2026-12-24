package com.tawakkul.core.audio.download

import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeRecitationDownloads
import com.tawakkul.core.testing.FakeRecitationPlayer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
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

        assertEquals(
            OfflineOffer.Listen(Recitation.Minshawi, SurahRecitation(Recitation.Alafasy, 2)),
            help.offer.first(),
        )
    }

    @Test
    fun prefersAnotherStyleOfTheSameReciter() = runTest {
        downloads.save(Recitation.Husary, 2)
        downloads.save(Recitation.AbdulBasit, 2)
        player.playback.value = FakeRecitationPlayer
            .playbackOf(VerseKey(2, 5), last = 6, recitation = Recitation.AbdulBasitMujawwad)
            .copy(status = PlaybackStatus.Waiting)

        assertEquals(
            OfflineOffer.Listen(Recitation.AbdulBasit, SurahRecitation(Recitation.AbdulBasitMujawwad, 2)),
            help.offer.first(),
        )
    }

    @Test
    fun offersTheSameReciterAgainForAnotherChoiceOrSurah() = runTest(UnconfinedTestDispatcher()) {
        listOf(2, 3).forEach { downloads.save(Recitation.Minshawi, it) }
        waitAt(VerseKey(2, 5))
        val offers = mutableListOf<OfflineOffer?>()
        backgroundScope.launch { help.offer.collect { offers += it } }

        player.playback.update { it?.run { copy(passage = passage.copy(recitation = Recitation.Husary)) } }
        player.playback.value = FakeRecitationPlayer
            .playbackOf(VerseKey(3, 1), last = 2, recitation = Recitation.Husary)
            .copy(status = PlaybackStatus.Waiting)

        assertEquals(
            listOf(
                SurahRecitation(Recitation.Alafasy, 2),
                SurahRecitation(Recitation.Husary, 2),
                SurahRecitation(Recitation.Husary, 3),
            ).map { OfflineOffer.Listen(Recitation.Minshawi, it) },
            offers,
        )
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

    private fun offer(requested: Boolean) = OfflineOffer.Download(Recitation.Alafasy, VerseKey(2, 5), requested)
}
