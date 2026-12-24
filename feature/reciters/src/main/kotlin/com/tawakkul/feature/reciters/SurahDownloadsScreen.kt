package com.tawakkul.feature.reciters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.NumberCookie
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.localizedSize
import com.tawakkul.core.quran.surahName

internal data class SurahDownloadsActions(
    val onBack: () -> Unit = {},
    val onDownload: (surah: Int) -> Unit = {},
    val onDownloadAll: () -> Unit = {},
    val onDownloadNow: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRemove: (surah: Int) -> Unit = {},
    val onCancelAll: () -> Unit = {},
    val onDeleteAll: () -> Unit = {},
)

@Composable
internal fun SurahDownloadsScreen(
    state: SurahDownloadsUiState,
    actions: SurahDownloadsActions,
    modifier: Modifier = Modifier,
) {
    var deleting by rememberSaveable { mutableStateOf<Int?>(null) }
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(state.recitation.reciter), onBack = actions.onBack) },
    ) { padding ->
        if (state !is SurahDownloadsUiState.Ready) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(dimensionResource(R.dimen.reciters_margin)),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.padding(padding),
        ) {
            item {
                WholeQuranCard(
                    state = state,
                    actions = actions,
                    onDeleteAll = { deleting = EVERY_SURAH },
                    modifier = Modifier.padding(bottom = dimensionResource(R.dimen.reciters_gap)),
                )
            }
            itemsIndexed(state.surahs, key = { _, row -> row.surah.number }) { index, row ->
                SurahDownloadItem(row, index, state.surahs.size, actions, onDelete = { deleting = row.surah.number })
            }
        }
        deleting?.let { surah -> DeleteQuestion(state, surah, actions, onDismiss = { deleting = null }) }
    }
}

@Composable
private fun DeleteQuestion(
    state: SurahDownloadsUiState.Ready,
    deleting: Int,
    actions: SurahDownloadsActions,
    onDismiss: () -> Unit,
) {
    val row = state.surahs.find { it.surah.number == deleting }
    val question = if (row == null) {
        stringResource(R.string.reciters_delete_all_question, stringResource(state.recitation.reciter))
    } else {
        stringResource(R.string.reciters_delete_surah_question, surahName(row.surah))
    }
    val removed = listOfNotNull(row).ifEmpty { state.saved }
    DeleteDialog(
        question = question,
        bytes = removed.sumOf { it.download?.savedBytes ?: 0L },
        onDelete = {
            if (row == null) actions.onDeleteAll() else actions.onRemove(deleting)
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun SurahDownloadItem(
    row: SurahRow,
    index: Int,
    count: Int,
    actions: SurahDownloadsActions,
    onDelete: () -> Unit,
) {
    val name = surahName(row.surah)
    val size = localizedSize(row.size)
    ListItem(
        colors = itemColors(),
        modifier = Modifier.clip(ListItemDefaults.segmentedShapes(index = index, count = count).shape),
        leadingContent = { NumberCookie(row.surah.number) },
        trailingContent = {
            when {
                row.download == null -> ItemButton(
                    icon = DesignR.drawable.designsystem_ic_download,
                    label = stringResource(R.string.reciters_download_surah, name, size),
                    onClick = { actions.onDownload(row.surah.number) },
                )

                row.isPending -> CancelButton(row.download, name) { actions.onRemove(row.surah.number) }

                else -> ItemButton(
                    icon = R.drawable.reciters_ic_delete,
                    label = stringResource(R.string.reciters_delete_surah, name),
                    onClick = onDelete,
                )
            }
        },
        supportingContent = { Text(row.download?.let { surahFacts(it, size) } ?: size) },
    ) {
        Text(name)
    }
}

@Composable
private fun surahFacts(download: SurahDownload, size: String): String {
    val status = when (download.status) {
        DownloadStatus.Saved -> R.string.reciters_downloaded
        DownloadStatus.Downloading -> R.string.reciters_downloading
        DownloadStatus.Failed -> return stringResource(R.string.reciters_failed)
        else -> return stringResource(R.string.reciters_facts, stringResource(R.string.reciters_queued), size)
    }
    return stringResource(R.string.reciters_facts, stringResource(status), size)
}

@Composable
private fun CancelButton(download: SurahDownload, name: String, onCancel: () -> Unit) {
    Box(contentAlignment = Alignment.Center) {
        if (download.status == DownloadStatus.Downloading) {
            CircularProgressIndicator(
                progress = { download.fraction },
                strokeWidth = dimensionResource(R.dimen.reciters_progress_stroke),
                modifier = Modifier.size(dimensionResource(R.dimen.reciters_circle)).clearAndSetSemantics {},
            )
        }
        ItemButton(
            icon = DesignR.drawable.designsystem_ic_close,
            label = stringResource(R.string.reciters_cancel_surah, name),
            onClick = onCancel,
        )
    }
}

@Composable
private fun ItemButton(icon: Int, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painter = painterResource(icon), contentDescription = label)
    }
}

private const val EVERY_SURAH = 0
