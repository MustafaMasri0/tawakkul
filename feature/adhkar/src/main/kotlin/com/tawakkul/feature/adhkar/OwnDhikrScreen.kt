package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.DhikrCounter
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.theme.ReadingTypography
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.ArabicSearchText
import kotlinx.coroutines.launch

internal class OwnDhikrActions(
    val onBack: () -> Unit = {},
    val onCount: () -> Unit = {},
    val onSetTimes: (Int) -> Unit = {},
    val onEdit: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onSettingsChange: ((AdhkarSettings) -> AdhkarSettings) -> Unit = {},
)

@Composable
internal fun OwnDhikrScreen(state: OwnDhikrUiState?, actions: OwnDhikrActions, modifier: Modifier = Modifier) {
    var showsTextSize by rememberSaveable { mutableStateOf(false) }
    var asksToDelete by rememberSaveable { mutableStateOf(false) }
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val reset = stringResource(R.string.adhkar_was_reset)
    val undo = stringResource(R.string.adhkar_undo)
    val count = {
        snackbars.currentSnackbarData?.dismiss()
        actions.onCount()
    }
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.adhkar_own),
                onBack = actions.onBack,
                actions = {
                    if (state != null) {
                        OverflowMenu(
                            listOf(
                                MenuChoice(R.string.adhkar_edit, actions.onEdit),
                                MenuChoice(DesignR.string.designsystem_text_size) { showsTextSize = true },
                                MenuChoice(R.string.adhkar_delete) { asksToDelete = true },
                            ),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state == null) return@Scaffold
        VibrateOnCount(state)
        CountingLayout(
            onTap = count,
            text = { OwnText(state, it) },
            counter = { DhikrCounter(state.dhikr.times, state.dhikr.target, count, Modifier.size(it)) },
            bottom = {
                ResetButton(
                    enabled = state.dhikr.times > 0 && !state.isFinished,
                    onReset = {
                        val times = state.dhikr.times
                        actions.onSetTimes(0)
                        scope.launch {
                            val answer = snackbars.showSnackbar(reset, undo)
                            if (answer == SnackbarResult.ActionPerformed) actions.onSetTimes(times)
                        }
                    },
                )
            },
            modifier = Modifier.padding(padding),
        )
        if (showsTextSize) {
            TextSizeSheet(
                size = state.textSize,
                onSizeChange = { size -> actions.onSettingsChange { it.copy(textSize = size) } },
                onDismiss = { showsTextSize = false },
            )
        }
        if (asksToDelete) DeleteDialog(onDelete = actions.onDelete, onDismiss = { asksToDelete = false })
    }
}

@Composable
private fun VibrateOnCount(state: OwnDhikrUiState) {
    val haptics = LocalHapticFeedback.current
    val times = state.dhikr.times
    var shown by remember { mutableIntStateOf(times) }
    LaunchedEffect(times) {
        val counted = times > shown || times == 1
        shown = times
        if (!counted) return@LaunchedEffect
        haptics.performHapticFeedback(
            if (state.isFinished) HapticFeedbackType.Confirm else HapticFeedbackType.SegmentTick,
        )
    }
}

@Composable
private fun OwnText(state: OwnDhikrUiState, modifier: Modifier = Modifier) {
    val isArabic = ArabicSearchText.containsArabic(state.dhikr.text)
    val style = if (isArabic) ReadingTypography.adhkarArabic else ReadingTypography.translation
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(R.dimen.adhkar_card_padding)),
    ) {
        Text(
            text = state.dhikr.text,
            style = style.at(state.textSize).copy(textDirection = TextDirection.Content),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ResetButton(enabled: Boolean, onReset: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().padding(dimensionResource(R.dimen.adhkar_margin)),
    ) {
        TextButton(onClick = onReset, enabled = enabled) { Text(stringResource(R.string.adhkar_reset)) }
    }
}

@Composable
private fun DeleteDialog(onDelete: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.adhkar_delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.adhkar_cancel)) } },
        title = { Text(stringResource(R.string.adhkar_delete_question)) },
        text = { Text(stringResource(R.string.adhkar_delete_detail)) },
        tonalElevation = dimensionResource(R.dimen.adhkar_flat),
    )
}
