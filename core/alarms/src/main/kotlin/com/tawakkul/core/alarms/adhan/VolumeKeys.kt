package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState

internal class VolumeKeys(context: Context, onPressed: () -> Unit) {
    val provider = object : VolumeProvider(VOLUME_CONTROL_RELATIVE, 1, 1) {
        override fun onAdjustVolume(direction: Int) {
            if (direction != 0) onPressed()
        }
    }

    private val session = MediaSession(context, "adhan").apply {
        setCallback(
            object : MediaSession.Callback() {
                override fun onPause() = onPressed()

                override fun onStop() = onPressed()
            },
        )
        setPlaybackToRemote(provider)
        setPlaybackState(
            PlaybackState.Builder()
                .setState(PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                .setActions(PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP or PlaybackState.ACTION_PLAY_PAUSE)
                .build(),
        )
        isActive = true
    }

    fun release() = session.release()
}
