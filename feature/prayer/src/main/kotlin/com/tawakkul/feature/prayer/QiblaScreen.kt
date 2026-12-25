package com.tawakkul.feature.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.data.CompassAccuracy
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.localizedDecimal
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.navigation.QiblaRoute
import com.tawakkul.core.navigation.panelEntry
import kotlin.math.abs
import kotlin.math.roundToInt

fun EntryProviderScope<NavKey>.qiblaEntry(onBack: () -> Unit) {
    panelEntry<QiblaRoute> {
        val viewModel = hiltViewModel<QiblaViewModel>()
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        QiblaScreen(state = state, onBack = onBack)
    }
}

@Composable
internal fun QiblaScreen(state: QiblaUiState, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val ready = state as? QiblaUiState.Ready
    Scaffold(
        modifier = modifier,
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.prayer_qibla_title),
                onBack = onBack,
                subtitle = ready?.city?.name(isArabicUi()),
            )
        },
    ) { padding ->
        if (ready != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(dimensionResource(R.dimen.prayer_qibla_margin)),
            ) {
                when (val guide = ready.guide) {
                    QiblaGuide.NearTheKaaba -> NearTheKaaba()
                    QiblaGuide.NoCompass -> WithoutCompass(ready)
                    is QiblaGuide.Compass -> WithCompass(ready, guide)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.WithCompass(state: QiblaUiState.Ready, guide: QiblaGuide.Compass) {
    val rounded = (guide.turn / SPOKEN_STEP.toFloat()).roundToInt() * SPOKEN_STEP
    val spoken = if (guide.isFacing) turnText(0) else turnText(rounded.takeIf { it != 0 } ?: guide.turn)
    Headline(
        text = turnText(if (guide.isFacing) 0 else guide.turn),
        detail = stringResource(R.string.prayer_qibla_facts, degrees(state.degrees), kilometers(state.kilometers)),
        modifier = Modifier.semantics {
            contentDescription = spoken
            liveRegion = LiveRegionMode.Polite
        },
    )
    QiblaDial(state.degrees, heading = guide.heading)
    Accuracy(guide.accuracy)
    Note(
        stringResource(
            when (guide.accuracy) {
                CompassAccuracy.Low -> R.string.prayer_compass_low_help
                else -> R.string.prayer_compass_help
            },
        ),
    )
}

@Composable
private fun ColumnScope.WithoutCompass(state: QiblaUiState.Ready) {
    Headline(
        text = stringResource(R.string.prayer_from_north, degrees(state.degrees)),
        detail = stringResource(R.string.prayer_to_makkah, kilometers(state.kilometers)),
    )
    QiblaDial(state.degrees, heading = null)
    val turn = state.degreesFromNorth
    val amount = degrees(abs(turn))
    Note(
        stringResource(
            if (turn < 0) R.string.prayer_no_compass_left else R.string.prayer_no_compass_right,
            amount,
        ),
    )
}

@Composable
private fun ColumnScope.NearTheKaaba() {
    Headline(
        text = stringResource(R.string.prayer_near_kaaba),
        detail = stringResource(R.string.prayer_near_kaaba_detail),
    )
}

@Composable
private fun ColumnScope.Headline(text: String, detail: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
    Text(
        text = detail,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = dimensionResource(R.dimen.prayer_qibla_line_gap)),
    )
}

@Composable
private fun Accuracy(accuracy: CompassAccuracy) {
    val colors = MaterialTheme.colorScheme
    val isLow = accuracy == CompassAccuracy.Low
    Surface(
        shape = CircleShape,
        color = if (isLow) colors.errorContainer else colors.surfaceContainerHigh,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.prayer_gap)),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = dimensionResource(R.dimen.prayer_accuracy_height))
                .padding(
                    start = dimensionResource(R.dimen.prayer_gap),
                    end = dimensionResource(R.dimen.prayer_margin),
                ),
        ) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_explore),
                contentDescription = null,
                tint = if (isLow) colors.onErrorContainer else colors.primary,
                modifier = Modifier.size(dimensionResource(R.dimen.prayer_accuracy_icon)),
            )
            Text(stringResource(accuracy.label), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(dimensionResource(R.dimen.prayer_margin)),
    )
}

@Composable
private fun turnText(turn: Int): String = when {
    turn == 0 -> stringResource(R.string.prayer_facing_qibla)
    turn < 0 -> stringResource(R.string.prayer_turn_left, degrees(-turn))
    else -> stringResource(R.string.prayer_turn_right, degrees(turn))
}

@Composable
private fun degrees(value: Int): String = stringResource(R.string.prayer_degrees, localizedNumber(value))

@Composable
private fun kilometers(value: Int): String = localizedDecimal(value.toFloat())

private val CompassAccuracy.label: Int
    get() = when (this) {
        CompassAccuracy.Low -> R.string.prayer_accuracy_low
        CompassAccuracy.Fair -> R.string.prayer_accuracy_fair
        CompassAccuracy.Good -> R.string.prayer_accuracy_good
    }

private const val SPOKEN_STEP = 10
