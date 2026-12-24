package com.tawakkul.core.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

@OptIn(UnstableApi::class)
internal class VersePlayer(player: Player) : ForwardingPlayer(player) {
    override fun seekToNext() {
        val next = (currentMediaItemIndex + 1 until mediaItemCount).firstOrNull { !isCurrentVerse(it) } ?: return
        seekTo(next, C.TIME_UNSET)
    }

    override fun seekToPrevious() {
        val previous = (currentMediaItemIndex - 1 downTo 0).firstOrNull { !isCurrentVerse(it) }
        seekTo(previous ?: 0, C.TIME_UNSET)
    }

    override fun seekToNextMediaItem() = seekToNext()

    override fun seekToPreviousMediaItem() = seekToPrevious()

    private fun isCurrentVerse(index: Int) = getMediaItemAt(index).mediaId == currentMediaItem?.mediaId
}
