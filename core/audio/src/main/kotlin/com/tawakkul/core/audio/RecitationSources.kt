package com.tawakkul.core.audio

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.SilenceMediaSource
import androidx.media3.exoplayer.source.WrappingMediaSource
import kotlin.time.Duration.Companion.milliseconds

@OptIn(UnstableApi::class)
internal class RecitationSources(private val verses: MediaSource.Factory) : MediaSource.Factory by verses {
    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val address = mediaItem.localConfiguration?.uri
        if (address?.scheme != SILENCE) return verses.createMediaSource(mediaItem)
        val silence = SilenceMediaSource.Factory()
            .setDurationUs(address.schemeSpecificPart.toLong().milliseconds.inWholeMicroseconds)
            .createMediaSource()
        silence.updateMediaItem(mediaItem)
        return FixedSilence(silence)
    }
}

@OptIn(UnstableApi::class)
private class FixedSilence(silence: MediaSource) : WrappingMediaSource(silence) {
    override fun canUpdateMediaItem(mediaItem: MediaItem): Boolean =
        mediaItem.localConfiguration?.uri == getMediaItem().localConfiguration?.uri
}

internal fun silenceAddress(millis: Long): Uri = Uri.fromParts(SILENCE, millis.toString(), null)

private const val SILENCE = "silence"
