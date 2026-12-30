package com.tawakkul

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.RecitationService
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.rules.ExternalResource
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

@OptIn(UnstableApi::class)
class SilentRecitation(private val saved: Map<Int, IntRange>) : ExternalResource() {
    private val app by lazy { ApplicationProvider.getApplicationContext<Application>() }
    private val recitation by lazy { File(app.filesDir, "recitations/Alafasy_128kbps") }
    private val service by lazy { Robolectric.buildService(RecitationService::class.java) }

    val player: Player get() = checkNotNull(service.get().onGetSession(notification())).player

    override fun before() {
        saved.forEach(::save)
        service.create()
        shadowOf(app).setComponentNameAndServiceForBindService(
            ComponentName(app, RecitationService::class.java),
            service.get().onBind(Intent(MediaSessionService.SERVICE_INTERFACE)),
        )
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .build()
    }

    override fun after() {
        service.destroy()
    }

    private fun save(surah: Int, ayahs: IntRange) {
        val folder = File(recitation, surah.name()).apply { mkdirs() }
        File(recitation, "basmala.mp3").writeBytes(SilentMinutes)
        ayahs.forEach { File(folder, "${it.name()}.mp3").writeBytes(SilentMinutes) }
    }

    private fun Int.name() = toString().padStart(3, '0')

    private fun notification() = MediaSession.ControllerInfo.createTestOnlyControllerInfo(
        app.packageName,
        0,
        0,
        0,
        0,
        true,
        Bundle.EMPTY,
        true,
    )

    private companion object {
        const val RATE = 8_000
        const val SOUND = RATE * 2 * 180

        val SilentMinutes: ByteArray = ByteBuffer.allocate(44 + SOUND).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()).putInt(36 + SOUND).put("WAVEfmt ".toByteArray())
            putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            put("data".toByteArray()).putInt(SOUND)
        }.array()
    }
}
