package com.tawakkul.feature.prayer

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.ScreenTopBar

@Composable
internal fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    Scaffold(modifier = modifier, topBar = { ScreenTopBar(title = title, onBack = onBack) }) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(dimensionResource(R.dimen.prayer_margin)),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.padding(padding),
            content = content,
        )
    }
}

@Composable
internal fun SectionHeader(@StringRes title: Int, modifier: Modifier = Modifier) {
    val margin = dimensionResource(R.dimen.prayer_margin)
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(start = margin, end = margin, top = margin, bottom = dimensionResource(R.dimen.prayer_gap))
            .semantics { heading() },
    )
}

@Composable
internal fun SectionNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(
            horizontal = dimensionResource(R.dimen.prayer_margin),
            vertical = dimensionResource(R.dimen.prayer_gap),
        ),
    )
}

@Composable
internal fun LinkItem(
    title: String,
    detail: String?,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    SegmentedListItem(
        onClick = onClick,
        enabled = enabled,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = itemColors(),
        trailingContent = {
            Icon(painterResource(DesignR.drawable.designsystem_ic_chevron_right), contentDescription = null)
        },
        supportingContent = detail?.let { { Text(it) } },
        modifier = modifier,
    ) {
        Text(title)
    }
}

@Composable
internal fun SwitchItem(
    title: String,
    detail: String,
    index: Int,
    count: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    val colors = itemColors()
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onChange,
        shapes = shapes.copy(selectedShape = shapes.shape),
        colors = colors.copy(
            selectedContainerColor = colors.containerColor,
            selectedContentColor = colors.contentColor,
            selectedSupportingContentColor = colors.supportingContentColor,
        ),
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        supportingContent = { Text(detail) },
        modifier = modifier,
    ) {
        Text(title)
    }
}

@Composable
internal fun ChooseCityItem(onClick: () -> Unit, modifier: Modifier = Modifier) {
    LinkItem(
        title = stringResource(R.string.prayer_choose_city),
        detail = stringResource(R.string.prayer_needs_city),
        index = 0,
        count = 1,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
internal fun Stepper(value: String, lower: StepperButton, higher: StepperButton, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        StepButton(lower, R.drawable.prayer_ic_remove)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = dimensionResource(R.dimen.prayer_gap))
                .widthIn(min = dimensionResource(R.dimen.prayer_stepper_value))
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        StepButton(higher, R.drawable.prayer_ic_add)
    }
}

@Composable
internal fun StepperItem(
    title: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    detail: String? = null,
    stepper: @Composable () -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val needed = subcompose(StepperSlot.Measure) {
            StepperListItem(title, detail, index, count, below = false, stepper, Modifier.clearAndSetSemantics {})
        }.single().maxIntrinsicWidth(Constraints.Infinity)
        val below = needed > constraints.maxWidth
        val item = subcompose(if (below) StepperSlot.Below else StepperSlot.Beside) {
            StepperListItem(title, detail, index, count, below, stepper)
        }.single().measure(constraints)
        layout(item.width, item.height) { item.placeRelative(0, 0) }
    }
}

private enum class StepperSlot { Measure, Beside, Below }

@Composable
private fun StepperListItem(
    title: String,
    detail: String?,
    index: Int,
    count: Int,
    below: Boolean,
    stepper: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supporting: (@Composable () -> Unit)? = when {
        below -> {
            {
                Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.prayer_gap))) {
                    detail?.let { Text(it) }
                    stepper()
                }
            }
        }

        detail != null -> {
            { Text(detail) }
        }

        else -> null
    }
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = itemColors(),
        supportingContent = supporting,
        trailingContent = stepper.takeUnless { below },
        modifier = modifier,
    ) {
        Text(title)
    }
}

internal class StepperButton(val label: String, val enabled: Boolean, val onClick: () -> Unit)

@Composable
internal fun StepButton(button: StepperButton, icon: Int, modifier: Modifier = Modifier) {
    FilledTonalIconButton(onClick = button.onClick, enabled = button.enabled, modifier = modifier) {
        Icon(painterResource(icon), contentDescription = button.label)
    }
}

@Composable
internal fun itemColors(): ListItemColors = ListItemDefaults.segmentedColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
)
