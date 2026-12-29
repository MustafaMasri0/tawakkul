package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.StarMark
import com.tawakkul.core.designsystem.component.countOf
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.SetProgress

@Composable
internal fun AdhkarScreen(
    state: AdhkarUiState,
    onOpenSet: (AdhkarSet) -> Unit,
    onOpenDuas: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(R.string.adhkar_title), onBack = onBack) },
    ) { padding ->
        if (state is AdhkarUiState.Ready) {
            Column(
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_segment_gap)),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(horizontal = dimensionResource(R.dimen.adhkar_margin))
                    .padding(
                        top = dimensionResource(R.dimen.adhkar_gap),
                        bottom = dimensionResource(R.dimen.adhkar_page_bottom),
                    ),
            ) {
                MomentCard(state.moment, state.minutesLeft, onOpen = { onOpenSet(state.moment.set) })
                SectionTitle(R.string.adhkar_daily)
                state.sets.forEachIndexed { index, progress ->
                    SetRow(progress, index, state.sets.size, onOpen = { onOpenSet(progress.set) })
                }
                SectionTitle(R.string.adhkar_book)
                LinkRow(
                    title = stringResource(R.string.adhkar_duas),
                    detail = stringResource(R.string.adhkar_duas_detail),
                    icon = R.drawable.adhkar_ic_auto_stories,
                    index = 0,
                    count = 1,
                    onOpen = onOpenDuas,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(
                start = dimensionResource(R.dimen.adhkar_margin),
                top = dimensionResource(R.dimen.adhkar_page_bottom),
                bottom = dimensionResource(R.dimen.adhkar_section_bottom),
            )
            .semantics { heading() },
    )
}

@Composable
internal fun LinkRow(
    title: String,
    detail: String,
    icon: Int,
    index: Int,
    count: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onOpen,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier,
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        trailingContent = {
            Icon(painterResource(DesignR.drawable.designsystem_ic_chevron_right), contentDescription = null)
        },
        supportingContent = { Text(detail) },
    ) {
        Text(title)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MomentCard(progress: SetProgress, minutesLeft: Int, onOpen: () -> Unit) {
    val shapes = MaterialTheme.shapes
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = shapes.extraExtraLarge.copy(
            bottomStart = shapes.largeIncreased.bottomStart,
            bottomEnd = shapes.largeIncreased.bottomEnd,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_gap)),
            modifier = Modifier.padding(dimensionResource(R.dimen.adhkar_card_padding)),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_gap)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(progress.set.icon),
                    contentDescription = null,
                    modifier = Modifier.size(dimensionResource(R.dimen.adhkar_small_icon)),
                )
                Text(text = momentLabel(progress), style = MaterialTheme.typography.labelMedium)
            }
            Text(
                text = stringResource(progress.set.title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_gap)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (progress.isFinished) StarMark(contentDescription = null)
                Text(text = momentDetail(progress, minutesLeft), style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onOpen, modifier = Modifier.align(Alignment.End)) {
                Text(
                    stringResource(
                        when {
                            progress.isFinished -> R.string.adhkar_open
                            progress.isStarted -> R.string.adhkar_continue
                            else -> R.string.adhkar_start
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun momentDetail(progress: SetProgress, minutesLeft: Int): String = if (progress.isFinished) {
    stringResource(R.string.adhkar_finished)
} else {
    stringResource(
        R.string.adhkar_moment_detail,
        countOf(progress.saidCount, progress.dhikr.size),
        pluralStringResource(R.plurals.adhkar_about_minutes, minutesLeft, localizedNumber(minutesLeft)),
    )
}

@Composable
private fun SetRow(progress: SetProgress, index: Int, count: Int, onOpen: () -> Unit) {
    SegmentedListItem(
        onClick = onOpen,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(painterResource(progress.set.icon), contentDescription = null) },
        trailingContent = {
            when {
                progress.isFinished -> StarMark(contentDescription = stringResource(R.string.adhkar_finished))

                progress.isStarted -> Text(countOf(progress.saidCount, progress.dhikr.size))

                else -> Icon(
                    painter = painterResource(DesignR.drawable.designsystem_ic_chevron_right),
                    contentDescription = null,
                )
            }
        },
        supportingContent = { Text(stringResource(progress.set.time)) },
    ) {
        Text(stringResource(progress.set.shortTitle))
    }
}
