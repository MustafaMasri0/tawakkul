package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.OwnDhikrRepository
import com.tawakkul.core.model.OwnDhikr
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class OwnDhikrListViewModel @Inject constructor(own: OwnDhikrRepository) : ViewModel() {
    val dhikr: StateFlow<List<OwnDhikr>?> =
        own.dhikr.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)
}
