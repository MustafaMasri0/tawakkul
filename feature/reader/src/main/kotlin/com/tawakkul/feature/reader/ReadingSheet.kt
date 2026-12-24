package com.tawakkul.feature.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.TextSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadingSheet(
    settings: ReadingSettings,
    actions: ReadingActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, modifier = modifier) {
        BackWhileOpening(sheet, onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimensionResource(R.dimen.reader_sheet_padding))
                .padding(bottom = dimensionResource(R.dimen.reader_sheet_padding)),
        ) {
            SheetTitle(onDismiss)
            ViewGroup(settings.view, actions.onViewChange)
            if (settings.view == ReadingView.Mushaf) MushafHint()
            SheetLabel(R.string.reader_text_size)
            TextSizeControl(settings.textSize, settings.view != ReadingView.Mushaf, actions.onTextSizeChange)
            if (settings.view != ReadingView.Mushaf) PinchHint()
            SheetLabel(R.string.reader_line_spacing)
            LineSpacingGroup(
                selected = settings.lineSpacing,
                enabled = settings.view != ReadingView.Mushaf,
                onSelect = actions.onLineSpacingChange,
            )
            SheetLabel(R.string.reader_page_colour)
            PageColourGroup(settings.pageColour, actions.onPageColourChange)
            PageNumbersItem(
                checked = settings.pageNumbers,
                enabled = settings.view == ReadingView.Flowing,
                onCheckedChange = actions.onPageNumbersChange,
            )
        }
    }
}

@Composable
private fun SheetTitle(onDismiss: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = dimensionResource(R.dimen.reader_sheet_label_gap)),
    ) {
        Text(
            text = stringResource(R.string.reader_reading_view),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onDismiss) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_close),
                contentDescription = stringResource(R.string.reader_close),
            )
        }
    }
}

@Composable
private fun SheetLabel(label: Int) {
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(
                top = dimensionResource(R.dimen.reader_sheet_section_gap),
                bottom = dimensionResource(R.dimen.reader_sheet_label_gap),
            )
            .semantics { heading() },
    )
}

@Composable
private fun MushafHint() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().padding(top = dimensionResource(R.dimen.reader_sheet_gap)),
    ) {
        Text(
            text = stringResource(R.string.reader_mushaf_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(dimensionResource(R.dimen.reader_sheet_gap)),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ViewGroup(selected: ReadingView, onSelect: (ReadingView) -> Unit) {
    ConnectedGroup(
        options = ReadingView.entries,
        selected = selected,
        onSelect = onSelect,
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) { Text(stringResource(it.label), textAlign = TextAlign.Center) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LineSpacingGroup(selected: LineSpacing, enabled: Boolean, onSelect: (LineSpacing) -> Unit) {
    ConnectedGroup(
        options = LineSpacing.entries,
        selected = selected,
        onSelect = onSelect,
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        enabled = enabled,
    ) { Text(stringResource(it.label), textAlign = TextAlign.Center) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> ConnectedGroup(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    colors: ToggleButtonColors,
    enabled: Boolean = true,
    label: @Composable (T) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == selected,
                onCheckedChange = { onSelect(option) },
                enabled = enabled,
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = colors,
                contentPadding = PaddingValues(dimensionResource(R.dimen.reader_group_padding)),
                modifier = Modifier.weight(1f).fillMaxHeight().semantics { role = Role.RadioButton },
            ) { label(option) }
        }
    }
}

@Composable
private fun TextSizeControl(size: Int, enabled: Boolean, onSizeChange: (Int) -> Unit) {
    val sliderLabel = stringResource(R.string.reader_text_size)
    var requested by remember { mutableIntStateOf(size) }
    val sizeText = localizedNumber(requested)
    val sliderState = rememberSliderState(
        value = size.toFloat(),
        steps = (TextSize.MAX - TextSize.MIN) / TextSize.STEP - 1,
        trackRange = TextSize.MIN.toFloat()..TextSize.MAX.toFloat(),
    )
    val request = { next: Int ->
        requested = next
        sliderState.value = next.toFloat()
        onSizeChange(next)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_sheet_label_gap)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = { request(requested - TextSize.STEP) },
            enabled = enabled && requested > TextSize.MIN,
        ) {
            Icon(
                painter = painterResource(R.drawable.reader_ic_text_decrease),
                contentDescription = stringResource(R.string.reader_smaller_text),
            )
        }
        Slider(
            state = sliderState,
            onValueChange = { value ->
                sliderState.value = value
                val next = TextSize.nearest(value)
                if (next != requested) {
                    requested = next
                    onSizeChange(next)
                }
            },
            enabled = enabled,
            modifier = Modifier.weight(1f).semantics {
                contentDescription = sliderLabel
                stateDescription = sizeText
            },
        )
        FilledTonalIconButton(
            onClick = { request(requested + TextSize.STEP) },
            enabled = enabled && requested < TextSize.MAX,
        ) {
            Icon(
                painter = painterResource(R.drawable.reader_ic_text_increase),
                contentDescription = stringResource(R.string.reader_larger_text),
            )
        }
    }
}

@Composable
private fun PinchHint() {
    Text(
        text = stringResource(R.string.reader_pinch_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PageNumbersItem(checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        supportingContent = { Text(stringResource(R.string.reader_page_numbers_detail)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .padding(top = dimensionResource(R.dimen.reader_sheet_gap))
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        Text(stringResource(R.string.reader_page_numbers))
    }
}

private val ReadingView.label: Int
    get() = when (this) {
        ReadingView.Mushaf -> R.string.reader_view_mushaf
        ReadingView.Flowing -> R.string.reader_view_flowing
        ReadingView.VerseByVerse -> R.string.reader_view_verse_by_verse
    }

private val LineSpacing.label: Int
    get() = when (this) {
        LineSpacing.Compact -> R.string.reader_spacing_compact
        LineSpacing.Normal -> R.string.reader_spacing_normal
        LineSpacing.Relaxed -> R.string.reader_spacing_relaxed
    }
