package com.tawakkul.feature.reciters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.designsystem.component.localizedSize

@Composable
internal fun WholeQuranCard(
    state: SurahDownloadsUiState.Ready,
    actions: SurahDownloadsActions,
    onDeleteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val waiting = state.waitingFor()
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reciters_gap)),
            modifier = Modifier.padding(dimensionResource(R.dimen.reciters_margin)),
        ) {
            Text(
                text = stringResource(R.string.reciters_whole_quran),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(
                    R.string.reciters_facts,
                    localizedSize(state.size),
                    recitationFacts(state.recitation, state.saved.size),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.pending.isNotEmpty()) PendingProgress(state, waiting)
            CardButtons(state, waiting, actions, onDeleteAll)
        }
    }
}

@Composable
private fun PendingProgress(state: SurahDownloadsUiState.Ready, waiting: DownloadStatus?) {
    val requested = state.surahs.filter { it.download != null }
    val bytes = requested.sumOf { it.download?.savedBytes ?: 0L }
    val size = requested.sumOf { it.size }
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reciters_gap))) {
        LinearProgressIndicator(
            progress = { (bytes.toFloat() / size).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().padding(top = dimensionResource(R.dimen.reciters_gap)),
        )
        Text(
            text = waiting?.let { stringResource(it.message()) }
                ?: stringResource(R.string.reciters_progress, localizedSize(bytes), localizedSize(size)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = if (waiting == null) Modifier else Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun CardButtons(
    state: SurahDownloadsUiState.Ready,
    waiting: DownloadStatus?,
    actions: SurahDownloadsActions,
    onDeleteAll: () -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reciters_gap))) {
        when (waiting) {
            DownloadStatus.WaitingForWifi ->
                Button(onClick = actions.onDownloadNow) { Text(stringResource(R.string.reciters_download_now)) }

            DownloadStatus.NoSpace, DownloadStatus.Failed ->
                Button(onClick = actions.onRetry) { Text(stringResource(R.string.reciters_try_again)) }

            else -> if (!state.requestedAll) {
                Button(onClick = actions.onDownloadAll) { Text(stringResource(state.downloadAllLabel())) }
            }
        }
        if (state.pending.isNotEmpty()) {
            TextButton(onClick = actions.onCancelAll) { Text(stringResource(R.string.reciters_cancel)) }
        } else if (state.saved.isNotEmpty()) {
            TextButton(onClick = onDeleteAll) { Text(stringResource(R.string.reciters_delete_all)) }
        }
    }
}

private fun SurahDownloadsUiState.Ready.downloadAllLabel() =
    if (surahs.any { it.download != null }) R.string.reciters_download_rest else R.string.reciters_download_all

private fun SurahDownloadsUiState.Ready.waitingFor(): DownloadStatus? {
    val statuses = pending.mapNotNull { it.download?.status }.toSet()
    return listOf(
        DownloadStatus.NoSpace,
        DownloadStatus.WaitingForInternet,
        DownloadStatus.WaitingForWifi,
        DownloadStatus.Failed,
    ).firstOrNull { it in statuses && DownloadStatus.Downloading !in statuses }
}

private fun DownloadStatus.message() = when (this) {
    DownloadStatus.NoSpace -> R.string.reciters_no_space
    DownloadStatus.WaitingForWifi -> R.string.reciters_waiting_for_wifi
    DownloadStatus.WaitingForInternet -> R.string.reciters_waiting_for_internet
    DownloadStatus.Failed -> R.string.reciters_failed
    else -> R.string.reciters_downloading
}
