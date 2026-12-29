package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.QuickCloseSheet
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.TextSizeControl
import com.tawakkul.core.designsystem.component.countOf
import com.tawakkul.core.model.AdhkarTextSize

@Composable
internal fun AdhkarSetScreen(state: AdhkarSetUiState, actions: AdhkarSetActions, modifier: Modifier = Modifier) {
    val ready = state as? AdhkarSetUiState.Ready
    var page by remember { mutableIntStateOf(0) }
    var showsTextSize by rememberSaveable { mutableStateOf(false) }
    val shown = ready?.takeUnless { it.settings.plainReading }?.dhikr?.getOrNull(page)
    val snackbars = remember { SnackbarHostState() }
    val sharing = rememberDhikrSharing(snackbars)
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = {
            ScreenTopBar(
                title = stringResource(state.set.title),
                onBack = actions.onBack,
                subtitle = ready?.let { countOf((page + 1).coerceAtMost(it.dhikr.size), it.dhikr.size) },
                actions = {
                    if (ready != null) {
                        shown?.let {
                            FavoriteButton(it.isFavorite, onFavorite = { kept ->
                                actions.onFavorite(it.dhikr.id, kept)
                            })
                        }
                        OverflowMenu(
                            readingChoices(ready, shown, actions, sharing, onTextSize = { showsTextSize = true }) +
                                listOfNotNull(doneChoice(ready, actions)),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (ready != null) {
            Column(Modifier.fillMaxSize().padding(padding)) {
                LinearProgressIndicator(
                    progress = { ready.progress.saidCount.toFloat() / ready.dhikr.size },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dimensionResource(R.dimen.adhkar_margin)),
                )
                key(ready.progress.round) {
                    if (ready.settings.plainReading) {
                        PlainReading(ready, actions, sharing, onPageChange = { page = it })
                    } else {
                        CountedReading(ready, actions, onPageChange = { page = it })
                    }
                }
            }
        }
        if (ready != null && showsTextSize) {
            TextSizeSheet(
                size = ready.settings.textSize,
                onSizeChange = { size -> actions.onSettingsChange { it.copy(textSize = size) } },
                onDismiss = { showsTextSize = false },
            )
        }
    }
}

internal fun readingChoices(
    state: ReadingUi,
    shown: DhikrUi?,
    actions: AdhkarSetActions,
    sharing: DhikrSharing,
    canCount: Boolean = true,
    onTextSize: () -> Unit,
): List<MenuChoice> {
    val plain = state.settings.plainReading
    return listOfNotNull(
        shown?.let { MenuChoice(R.string.adhkar_copy) { sharing.copy(it) } },
        shown?.let { MenuChoice(R.string.adhkar_share) { sharing.share(it) } },
        MenuChoice(if (plain) R.string.adhkar_one_by_one else R.string.adhkar_on_one_page) {
            actions.onSettingsChange { it.copy(plainReading = !plain) }
        }.takeIf { canCount },
        MenuChoice(DesignR.string.designsystem_text_size, onTextSize),
    )
}

private fun doneChoice(state: ReadingUi, actions: AdhkarSetActions): MenuChoice? = when {
    state.isMarkedDone -> MenuChoice(R.string.adhkar_mark_not_done) { actions.onMarkDone(false) }
    state.isFinished -> null
    else -> MenuChoice(R.string.adhkar_mark_done) { actions.onMarkDone(true) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TextSizeSheet(size: Int, onSizeChange: (Int) -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    QuickCloseSheet(sheet, onDismiss) {
        Column(
            Modifier
                .padding(horizontal = dimensionResource(R.dimen.adhkar_card_padding))
                .padding(bottom = dimensionResource(R.dimen.adhkar_card_padding)),
        ) {
            Text(
                text = stringResource(DesignR.string.designsystem_text_size),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(bottom = dimensionResource(R.dimen.adhkar_gap))
                    .semantics { heading() },
            )
            TextSizeControl(size, AdhkarTextSize.sizes, onSizeChange)
        }
    }
}
