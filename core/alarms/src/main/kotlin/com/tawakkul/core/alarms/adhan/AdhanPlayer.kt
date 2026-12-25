package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy

@OptIn(UnstableApi::class)
internal fun adhanPlayer(
    context: Context,
    usage: Int,
    source: Uri,
    parts: List<LongRange>,
    loudness: Float,
    remote: DataSource.Factory = DefaultHttpDataSource.Factory(),
) = ExoPlayer.Builder(context)
    .setMediaSourceFactory(
        DefaultMediaSourceFactory(DefaultDataSource.Factory(context, remote))
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(1)),
    )
    .setAudioAttributes(
        AudioAttributes.Builder().setUsage(usage).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
        usage != C.USAGE_ALARM,
    )
    .setWakeMode(C.WAKE_MODE_LOCAL)
    .build()
    .apply {
        trackSelectionParameters = trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .build()
        volume = loudness
        setMediaItems(parts.map { source.clippedTo(it) })
        prepare()
        play()
    }

private fun Uri.clippedTo(part: LongRange) = MediaItem.Builder()
    .setUri(this)
    .setClippingConfiguration(
        MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(part.first)
            .setEndPositionMs(part.last)
            .build(),
    )
    .build()
