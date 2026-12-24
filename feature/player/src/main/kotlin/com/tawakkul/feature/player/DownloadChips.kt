package com.tawakkul.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.localizedSize

@Composable
internal fun DownloadChip(download: SurahDownload?, size: Long, actions: PlayerActions, modifier: Modifier = Modifier) {
    val saved = download?.status == DownloadStatus.Saved
    PlayerChip(
        label = download?.label() ?: stringResource(R.string.player_download, localizedSize(size)),
        icon = if (saved) R.drawable.player_ic_download_done else DesignR.drawable.designsystem_ic_download,
        onClick = if (download == null) actions.onDownload else actions.onOpenDownloads,
        modifier = modifier,
    )
}

@Composable
internal fun DownloadNowChip(onClick: () -> Unit, modifier: Modifier = Modifier) = PlayerChip(
    label = stringResource(R.string.player_download_now),
    onClick = onClick,
    modifier = modifier,
)

@Composable
private fun SurahDownload.label() = when (status) {
    DownloadStatus.Saved -> stringResource(R.string.player_downloaded)

    DownloadStatus.Downloading ->
        stringResource(R.string.player_downloading, localizedNumber((fraction * PERCENT).toInt()))

    DownloadStatus.Queued -> stringResource(R.string.player_download_queued)

    DownloadStatus.WaitingForWifi -> stringResource(R.string.player_waiting_for_wifi)

    DownloadStatus.WaitingForInternet -> stringResource(R.string.player_waiting_for_internet)

    DownloadStatus.NoSpace -> stringResource(R.string.player_no_space)

    DownloadStatus.Failed -> stringResource(R.string.player_download_failed)
}

private const val PERCENT = 100
