package com.tawakkul.core.audio

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy.LoadErrorInfo

@OptIn(UnstableApi::class)
internal fun ExoPlayer.Builder.forRecitation(context: Context, audio: DataSource.Factory): ExoPlayer.Builder =
    setMediaSourceFactory(
        RecitationSources(
            DefaultMediaSourceFactory(context)
                .setDataSourceFactory(audio)
                .setLoadErrorHandlingPolicy(KeepTryingPolicy()),
        ),
    )
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .setMaxSeekToPreviousPositionMs(Long.MAX_VALUE)
        .setStuckBufferingDetectionTimeoutMs(Int.MAX_VALUE)

@OptIn(UnstableApi::class)
private class KeepTryingPolicy : DefaultLoadErrorHandlingPolicy(Int.MAX_VALUE) {
    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorInfo): Long {
        val code = (loadErrorInfo.exception as? InvalidResponseCodeException)?.responseCode
        return if (code in MissingAudio) C.TIME_UNSET else super.getRetryDelayMsFor(loadErrorInfo)
    }
}

private val MissingAudio = setOf(400, 401, 403, 404, 410)
