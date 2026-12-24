package com.tawakkul.core.audio

import com.tawakkul.core.model.VerseKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class RecitationFollow @Inject constructor() {
    private val mutableFollowing = MutableStateFlow(false)

    var leftAt: VerseKey? = null
        private set

    val following: StateFlow<Boolean> = mutableFollowing.asStateFlow()

    fun start() {
        leftAt = null
        mutableFollowing.value = true
    }

    fun stop() {
        leftAt = null
        mutableFollowing.value = false
    }

    fun leaveAt(verse: VerseKey) {
        mutableFollowing.value = false
        leftAt = verse
    }
}
