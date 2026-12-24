package com.tawakkul.feature.player

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

@Composable
fun MobileDataQuestion(modifier: Modifier = Modifier, viewModel: MobileDataViewModel = hiltViewModel()) {
    val asking by viewModel.asking.collectAsStateWithLifecycle()
    if (asking) MobileDataDialog(viewModel::onListen, viewModel::onWaitForWifi, modifier)
}

@Composable
internal fun MobileDataDialog(onListen: () -> Unit, onWaitForWifi: () -> Unit, modifier: Modifier = Modifier) {
    AlertDialog(
        onDismissRequest = onWaitForWifi,
        confirmButton = { TextButton(onClick = onListen) { Text(stringResource(R.string.player_listen)) } },
        dismissButton = {
            TextButton(onClick = onWaitForWifi) { Text(stringResource(R.string.player_wait_for_wifi)) }
        },
        title = { Text(stringResource(R.string.player_on_mobile_data)) },
        tonalElevation = 0.dp,
        modifier = modifier,
    )
}
