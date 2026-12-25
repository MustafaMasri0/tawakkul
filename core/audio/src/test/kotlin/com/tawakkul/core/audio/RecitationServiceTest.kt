package com.tawakkul.core.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.test.core.app.ApplicationProvider
import com.google.common.util.concurrent.ListenableFuture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecitationServiceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val service = Robolectric.buildService(
        RecitationService::class.java,
        Intent(MediaSessionService.SERVICE_INTERFACE),
    ).create()

    @Test
    fun theAppQueuesVersesAndMovesByVerse() {
        val session = checkNotNull(session())
        val controller = MediaController.Builder(context, session.token).buildAsync().finished()

        controller.setMediaItems(listOf("2:255", "2:256").map(::item))
        controller.seekTo(1, 0L)
        idle()
        assertEquals("2:256", session.player.currentMediaItem?.mediaId)
        val address = session.player.currentMediaItem?.localConfiguration?.uri
        assertEquals("https://example.com/2:256.mp3", address.toString())

        controller.seekTo(1, 1_500L)
        idle()
        assertEquals(1_500L, session.player.currentPosition)

        controller.seekToPrevious()
        idle()
        assertEquals("2:255", session.player.currentMediaItem?.mediaId)
        assertFalse(controller.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM))
        controller.release()
    }

    @Test
    fun closingTheServiceEndsTheSession() {
        val session = checkNotNull(session())

        service.destroy()

        assertTrue(((session.player as ForwardingPlayer).wrappedPlayer as ExoPlayer).isReleased)
    }

    private fun session(): MediaSession? = service.get().onGetSession(
        MediaSession.ControllerInfo.createTestOnlyControllerInfo(
            context.packageName,
            0,
            0,
            0,
            0,
            true,
            Bundle.EMPTY,
            true,
        ),
    )

    private fun item(verse: String) =
        MediaItem.Builder().setMediaId(verse).setUri("https://example.com/$verse.mp3").build()

    private fun <T> ListenableFuture<T>.finished(): T {
        while (!isDone) idle()
        return get()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
