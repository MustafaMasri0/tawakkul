package com.tawakkul.feature.player

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tawakkul.core.audio.download.OfflineOffer
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.rememberNotificationRequest

@Composable
fun OfflineSnackbar(modifier: Modifier = Modifier, viewModel: OfflineHelpViewModel = hiltViewModel()) {
    val offer by viewModel.offer.collectAsStateWithLifecycle()
    val askForNotifications = rememberNotificationRequest()
    OfflineSnackbar(
        offer = offer,
        onAccept = {
            if (it is OfflineOffer.Download) askForNotifications()
            viewModel.onAccept(it)
        },
        modifier = modifier,
    )
}

@Composable
internal fun OfflineSnackbar(offer: OfflineOffer?, onAccept: (OfflineOffer) -> Unit, modifier: Modifier = Modifier) {
    val snackbars = remember { SnackbarHostState() }
    val accept by rememberUpdatedState(onAccept)
    val message = offer?.message()
    val action = offer?.action()
    LaunchedEffect(offer) {
        if (offer == null || message == null) return@LaunchedEffect
        val result = snackbars.showSnackbar(message, action, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) accept(offer)
    }
    SnackbarHost(
        hostState = snackbars,
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = dimensionResource(R.dimen.player_snackbar_bottom)),
    )
}

@Composable
private fun OfflineOffer.message() = when (this) {
    is OfflineOffer.Listen -> stringResource(
        R.string.player_offline_other_reciter,
        stringResource(recitation.reciter),
        stringResource(recitation.style.label),
    )

    is OfflineOffer.Download -> stringResource(R.string.player_offline_verse, localizedNumber(verse.ayah))
}

@Composable
private fun OfflineOffer.action() = when (this) {
    is OfflineOffer.Listen -> stringResource(R.string.player_listen)
    is OfflineOffer.Download -> if (requested) null else stringResource(R.string.player_download_surah)
}
