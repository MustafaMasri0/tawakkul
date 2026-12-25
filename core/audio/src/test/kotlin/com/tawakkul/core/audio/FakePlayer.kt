package com.tawakkul.core.audio

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

@OptIn(UnstableApi::class)
internal class FakePlayer : SimpleBasePlayer(Looper.getMainLooper()) {
    private var queue: List<MediaItemData> = emptyList()
    val items: List<MediaItem> get() = queue.map(MediaItemData::mediaItem)
    private var index = 0
    private var speed = PlaybackParameters.DEFAULT
    private var position = 0L
    private var state = STATE_IDLE
    private var wanted = false
    private var error: PlaybackException? = null
    private var suppression = PLAYBACK_SUPPRESSION_REASON_NONE

    fun reach(index: Int, position: Long = 0L) = change {
        this.index = index
        this.position = position
        state = STATE_READY
    }

    fun finishItem() = if (index < items.lastIndex) reach(index + 1) else end()

    fun buffer() = change { state = STATE_BUFFERING }

    fun load() = change { state = STATE_READY }

    fun end() = change { state = STATE_ENDED }

    fun fail() = change {
        error = PlaybackException("missing", null, PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
        state = STATE_IDLE
    }

    fun pauseByItself() = change { wanted = false }

    fun loseFocusBriefly() = change { suppression = PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS }

    fun regainFocus() = change { suppression = PLAYBACK_SUPPRESSION_REASON_NONE }

    private fun change(edit: () -> Unit) {
        edit()
        invalidateState()
    }

    override fun getState(): State = State.Builder()
        .setAvailableCommands(Player.Commands.Builder().addAllCommands().build())
        .setPlaylist(queue)
        .setCurrentMediaItemIndex(if (items.isEmpty()) C.INDEX_UNSET else index)
        .setContentPositionMs(position)
        .setPlaybackState(if (items.isEmpty()) STATE_IDLE else state)
        .setPlayerError(error)
        .setPlaybackSuppressionReason(suppression)
        .setPlaybackParameters(speed)
        .setPlayWhenReady(wanted, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        .setMaxSeekToPreviousPositionMs(Long.MAX_VALUE)
        .build()

    override fun handleSetMediaItems(items: List<MediaItem>, index: Int, position: Long) = done {
        queue = items.map(::data)
        this.index = index.coerceAtLeast(0)
        this.position = position.coerceAtLeast(0L)
    }

    override fun handleReplaceMediaItems(from: Int, to: Int, items: List<MediaItem>) = done {
        check(index !in from until to)
        queue = queue.take(from) + items.map(::data) + queue.drop(to)
        if (index >= to) index += items.size - (to - from)
    }

    override fun handleRemoveMediaItems(from: Int, to: Int) = done {
        queue = queue.take(from) + queue.drop(to)
        if (index >= to) index -= to - from
    }

    override fun handleSetPlaybackParameters(playbackParameters: PlaybackParameters) = done {
        speed = playbackParameters
    }

    override fun handlePrepare() = done {
        error = null
        state = STATE_BUFFERING
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean) = done { wanted = playWhenReady }

    override fun handleStop() = done { state = STATE_IDLE }

    override fun handleSeek(index: Int, position: Long, command: Int) = done {
        this.index = index
        this.position = if (position == C.TIME_UNSET) 0L else position
    }

    private fun data(item: MediaItem) = MediaItemData.Builder(Any()).setMediaItem(item).build()

    private fun done(edit: () -> Unit): ListenableFuture<*> {
        edit()
        return Futures.immediateVoidFuture()
    }
}
