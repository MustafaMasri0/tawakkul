package com.tawakkul.core.audio

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

@OptIn(UnstableApi::class)
internal class FakePlayer : SimpleBasePlayer(Looper.getMainLooper()) {
    var items: List<MediaItem> = emptyList()
        private set
    private var index = 0
    private var position = 0L
    private var state = STATE_IDLE
    private var wanted = false
    private var error: PlaybackException? = null

    fun reach(index: Int, position: Long = 0L) = change {
        this.index = index
        this.position = position
        state = STATE_READY
    }

    fun buffer() = change { state = STATE_BUFFERING }

    fun load() = change { state = STATE_READY }

    fun end() = change { state = STATE_ENDED }

    fun fail() = change {
        error = PlaybackException("missing", null, PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
        state = STATE_IDLE
    }

    fun pauseByItself() = change { wanted = false }

    private fun change(edit: () -> Unit) {
        edit()
        invalidateState()
    }

    override fun getState(): State = State.Builder()
        .setAvailableCommands(Player.Commands.Builder().addAllCommands().build())
        .setPlaylist(items.mapIndexed { index, item -> MediaItemData.Builder(index).setMediaItem(item).build() })
        .setCurrentMediaItemIndex(if (items.isEmpty()) C.INDEX_UNSET else index)
        .setContentPositionMs(position)
        .setPlaybackState(if (items.isEmpty()) STATE_IDLE else state)
        .setPlayerError(error)
        .setPlayWhenReady(wanted, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        .setMaxSeekToPreviousPositionMs(Long.MAX_VALUE)
        .build()

    override fun handleSetMediaItems(items: List<MediaItem>, index: Int, position: Long) = done {
        this.items = items
        this.index = if (index == C.INDEX_UNSET) 0 else index
        this.position = 0L
    }

    override fun handleRemoveMediaItems(from: Int, to: Int) = done { items = emptyList() }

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

    private fun done(edit: () -> Unit): ListenableFuture<*> {
        edit()
        return Futures.immediateVoidFuture()
    }
}
