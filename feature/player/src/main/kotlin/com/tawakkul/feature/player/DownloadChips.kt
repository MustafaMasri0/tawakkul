package com.tawakkul.feature.player

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.localizedSize

@Composable
internal fun DownloadChips(
    download: SurahDownload?,
    size: Long,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.player_small_gap),
            Alignment.CenterHorizontally,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (download == null) {
            PlayerChip(
                label = stringResource(R.string.player_download, localizedSize(size)),
                icon = DesignR.drawable.designsystem_ic_download,
                onClick = actions.onDownload,
            )
        } else {
            PlayerChip(
                label = download.label(),
                icon = if (download.status == DownloadStatus.Saved) {
                    R.drawable.player_ic_download_done
                } else {
                    DesignR.drawable.designsystem_ic_download
                },
                onClick = actions.onOpenDownloads,
            )
        }
        if (download?.status == DownloadStatus.WaitingForWifi) {
            PlayerChip(label = stringResource(R.string.player_download_now), onClick = actions.onDownloadNow)
        }
    }
}

@Composable
private fun PlayerChip(label: String, onClick: () -> Unit, @DrawableRes icon: Int? = null) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = icon?.let { { Icon(painter = painterResource(it), contentDescription = null) } },
        shape = CircleShape,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = null,
    )
}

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
