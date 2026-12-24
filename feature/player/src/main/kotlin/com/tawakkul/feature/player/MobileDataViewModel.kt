package com.tawakkul.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.MobileDataGate
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MobileDataViewModel @Inject constructor(private val gate: MobileDataGate) : ViewModel() {
    val asking: StateFlow<Boolean> = gate.asking.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    fun onListen() = gate.listen()

    fun onWaitForWifi() = gate.waitForWifi()
}
