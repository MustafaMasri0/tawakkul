package com.tawakkul.feature.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.adhkarSetIcon
import com.tawakkul.core.designsystem.component.adhkarSetNameResource
import com.tawakkul.core.designsystem.component.adhkarSetShortNameResource
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.countOf
import com.tawakkul.core.designsystem.component.countdownTo
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.component.prayerName
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Surah
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.navigation.PlayerRoute
import com.tawakkul.core.quran.surahName
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecitationPill(recitation: ReaderRecitation, surah: Surah, hubOpen: Boolean, actions: ToolbarActions) {
    val waiting = recitation.status == PlaybackStatus.Waiting
    val waitingText = stringResource(R.string.reader_waiting_for_internet)
    val name = surahName(surah)
    val ayah = localizedNumber(recitation.spot.verse.key.ayah)
    val shown = if (waiting) waitingText else stringResource(R.string.reader_verse_title, name, ayah)
    val description = stringResource(R.string.reader_open_player, shown)
    val progress by remember(recitation.progress) { recitation.progress.map { it.fraction } }.collectAsState(0f)
    PillLayout(hubOpen, actions.onOpenHub) {
        SplitButtonDefaults.TonalLeadingButton(
            onClick = { actions.onOpen(PlayerRoute) },
            modifier = Modifier
                .widthIn(max = pillWidth())
                .progressRing(MaterialTheme.colorScheme.primary) { progress }
                .semantics { contentDescription = description },
        ) {
            Icon(
                painter = painterResource(
                    if (waiting) {
                        DesignR.drawable.designsystem_ic_cloud_off
                    } else {
                        DesignR.drawable.designsystem_ic_graphic_eq
                    },
                ),
                contentDescription = null,
                modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            if (waiting) {
                PillLabel(waitingText)
            } else {
                PillLabel(name, Modifier.weight(1f, fill = false))
                Text(text = " $ayah", maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LivePill(liveState: LiveState, hubOpen: Boolean, actions: ToolbarActions) {
    var asksToDismiss by remember(liveState.destination) { mutableStateOf(false) }
    PillLayout(hubOpen, actions.onOpenHub) {
        Box {
            SplitButtonDefaults.TonalLeadingButton(
                onClick = { actions.onOpen(liveState.destination) },
                modifier = Modifier
                    .widthIn(max = pillWidth())
                    .then(if (liveState.canBeDismissed) Modifier.dismissible { asksToDismiss = true } else Modifier),
            ) {
                Icon(
                    painter = painterResource(liveState.icon),
                    contentDescription = null,
                    modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                PillLabel(liveState.label, shrinks = true)
            }
            DropdownMenu(
                expanded = asksToDismiss,
                onDismissRequest = { asksToDismiss = false },
                offset = DpOffset(0.dp, -dimensionResource(R.dimen.reader_pill_menu_gap)),
                shape = MaterialTheme.shapes.large,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 0.dp,
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.reader_not_now)) },
                    onClick = {
                        asksToDismiss = false
                        actions.onDismissLiveState(liveState)
                    },
                )
            }
        }
    }
}

@Composable
private fun Modifier.dismissible(onAsk: () -> Unit): Modifier {
    val label = stringResource(R.string.reader_not_now)
    val haptics = LocalHapticFeedback.current
    val ask by rememberUpdatedState(onAsk)
    return this
        .semantics {
            onLongClick(label) {
                ask()
                true
            }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    waitForUpOrCancellation(PointerEventPass.Initial)
                    true
                }
                if (released == null) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    ask()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
        }
}

private val LiveState.icon: Int
    get() = when (this) {
        is LiveState.Adhkar -> adhkarSetIcon(set)
        LiveState.SetPrayerTimes, is LiveState.NextPrayer -> DesignR.drawable.designsystem_ic_schedule
    }

private val LiveState.label: String
    @Composable
    get() = when (this) {
        LiveState.SetPrayerTimes -> stringResource(R.string.reader_set_prayer_times)

        is LiveState.Adhkar -> {
            val name = stringResource(adhkarSetShortNameResource(set))
            said?.let { stringResource(R.string.reader_adhkar_count, name, countOf(it, size)) }
                ?: if (set == AdhkarSet.AfterPrayer) name else stringResource(adhkarSetNameResource(set))
        }

        is LiveState.NextPrayer -> {
            val name = prayerName(prayer, isJumuah)
            countdown?.let { countdownTo(name, it) }
                ?: stringResource(R.string.reader_next_prayer, name, clockTime(time))
        }
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PillLayout(hubOpen: Boolean, onOpenHub: () -> Unit, leadingButton: @Composable () -> Unit) {
    SplitButtonLayout(
        leadingButton = leadingButton,
        trailingButton = {
            SplitButtonDefaults.TonalTrailingButton(checked = hubOpen, onCheckedChange = { onOpenHub() }) {
                HubIcon(hubOpen)
            }
        },
    )
}

@Composable
private fun PillLabel(text: String, modifier: Modifier = Modifier, shrinks: Boolean = false) {
    val smallest = MaterialTheme.typography.labelSmall.fontSize
    Text(
        text = text,
        autoSize = if (shrinks) TextAutoSize.StepBased(smallest, LocalTextStyle.current.fontSize) else null,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun pillWidth(): Dp = min(
    dimensionResource(R.dimen.reader_pill_width),
    LocalWindowInfo.current.containerDpSize.width - dimensionResource(R.dimen.reader_pill_surroundings),
)
