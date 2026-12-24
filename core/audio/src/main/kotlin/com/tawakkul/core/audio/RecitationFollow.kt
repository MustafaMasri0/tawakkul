package com.tawakkul.core.audio

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class RecitationFollow @Inject constructor() {
    private val mutableFollowing = MutableStateFlow(false)

    val following: StateFlow<Boolean> = mutableFollowing.asStateFlow()

    fun start() {
        mutableFollowing.value = true
    }

    fun stop() {
        mutableFollowing.value = false
    }
}
