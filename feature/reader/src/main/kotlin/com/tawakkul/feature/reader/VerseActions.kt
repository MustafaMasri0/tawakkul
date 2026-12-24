package com.tawakkul.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.QuickCloseSheet
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.Surah
import com.tawakkul.core.quran.surahName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VerseActionsSheet(
    selection: VerseSelection,
    bookmarked: Boolean,
    actions: VerseActions,
    onHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    QuickCloseSheet(
        sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden),
        onDismiss = actions.onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.onSizeChanged { onHeight(it.height) },
    ) {
        VerseActionsContent(selection, bookmarked, actions)
    }
}

@Composable
internal fun VerseActionsContent(
    selection: VerseSelection,
    bookmarked: Boolean,
    actions: VerseActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = dimensionResource(R.dimen.reader_verse_sheet_padding))
            .padding(bottom = dimensionResource(R.dimen.reader_verse_sheet_bottom)),
    ) {
        SheetHeader(selection, actions.onDismiss)
        FlowRow(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_verse_sheet_padding)),
            maxItemsInEachRow = if (usesLargeText()) LARGE_TEXT_ACTIONS_PER_ROW else Int.MAX_VALUE,
            modifier = Modifier.fillMaxWidth(),
        ) {
            SheetButton(
                icon = DesignR.drawable.designsystem_ic_play,
                label = if (selection.single == null) R.string.reader_play else R.string.reader_action_play_from_here,
                onClick = actions.onPlay,
                modifier = Modifier.weight(1f),
                highlighted = true,
            )
            if (selection.single != null) {
                BookmarkAction(bookmarked, actions.onToggleBookmark, Modifier.weight(1f))
            }
            SheetButton(R.drawable.reader_ic_copy, R.string.reader_action_copy, actions.onCopy, Modifier.weight(1f))
            SheetButton(
                R.drawable.reader_ic_share,
                R.string.reader_action_share,
                actions.onShare,
                Modifier.weight(1f),
            )
            SheetButton(
                icon = R.drawable.reader_ic_select,
                label = R.string.reader_action_select_more,
                onClick = actions.onSelectMore,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SheetHeader(selection: VerseSelection, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val verse = selection.verses.first()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(
            start = dimensionResource(R.dimen.reader_verse_sheet_header_start),
            bottom = dimensionResource(R.dimen.reader_verse_sheet_header_bottom),
        ),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = verseTitle(selection.surah, selection),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(
                    R.string.reader_verse_details,
                    localizedNumber(verse.page),
                    localizedNumber(verse.juz),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_close),
                contentDescription = stringResource(R.string.reader_close),
            )
        }
    }
}

internal data class VerseActions(
    val onPlay: () -> Unit = {},
    val onToggleBookmark: () -> Unit = {},
    val onCopy: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onSelectMore: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)

@Composable
private fun BookmarkAction(bookmarked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val label = if (bookmarked) R.string.reader_action_bookmarked else R.string.reader_action_bookmark
    val icon = if (bookmarked) R.drawable.reader_ic_bookmark_added else R.drawable.reader_ic_bookmark_add
    val interactions = remember { MutableInteractionSource() }
    SheetAction(
        label = stringResource(label),
        modifier = modifier.toggleable(
            value = bookmarked,
            interactionSource = interactions,
            indication = null,
            role = Role.Checkbox,
            onValueChange = { onToggle() },
        ),
    ) { buttonModifier ->
        FilledIconToggleButton(
            checked = bookmarked,
            onCheckedChange = { onToggle() },
            colors = IconButtonDefaults.filledIconToggleButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            interactionSource = interactions,
            modifier = buttonModifier,
        ) {
            Icon(painter = painterResource(icon), contentDescription = null)
        }
    }
}

@Composable
private fun SheetButton(
    icon: Int,
    label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    SheetAction(
        label = stringResource(label),
        modifier = modifier.clickable(
            interactionSource = interactions,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        ),
    ) { buttonModifier ->
        FilledIconButton(
            onClick = onClick,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = if (highlighted) scheme.secondaryContainer else scheme.surface,
                contentColor = if (highlighted) scheme.onSecondaryContainer else scheme.onSurface,
            ),
            interactionSource = interactions,
            modifier = buttonModifier,
        ) {
            Icon(painter = painterResource(icon), contentDescription = null)
        }
    }
}

@Composable
private fun SheetAction(label: String, modifier: Modifier = Modifier, button: @Composable (Modifier) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_verse_action_gap)),
        modifier = modifier,
    ) {
        button(
            Modifier
                .size(dimensionResource(R.dimen.reader_verse_action_size))
                .focusProperties { canFocus = false }
                .clearAndSetSemantics {},
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SelectionToolbar(
    count: Int,
    onPlay: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        expandedShadowElevation = 0.dp,
        modifier = modifier,
    ) {
        IconButton(onClick = onDone) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_close),
                contentDescription = stringResource(R.string.reader_end_selection),
            )
        }
        Text(
            text = if (count == 1) {
                stringResource(R.string.reader_selection_hint)
            } else {
                pluralStringResource(R.plurals.reader_verses_selected, count, localizedNumber(count))
            },
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .widthIn(max = dimensionResource(R.dimen.reader_selection_label_width))
                .padding(horizontal = dimensionResource(R.dimen.reader_selection_label_padding)),
        )
        IconButton(onClick = onPlay) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_play),
                contentDescription = stringResource(R.string.reader_play),
            )
        }
        IconButton(onClick = onCopy) {
            Icon(
                painter = painterResource(R.drawable.reader_ic_copy),
                contentDescription = stringResource(R.string.reader_action_copy),
            )
        }
        IconButton(onClick = onShare) {
            Icon(
                painter = painterResource(R.drawable.reader_ic_share),
                contentDescription = stringResource(R.string.reader_action_share),
            )
        }
    }
}

@Composable
internal fun verseTitle(surah: Surah, selection: VerseSelection): String {
    val first = selection.verses.first().key.ayah
    val last = selection.verses.last().key.ayah
    return stringResource(R.string.reader_verse_title, surahName(surah), ayahRange(first, last))
}

@Composable
internal fun ayahRange(first: Int, last: Int): String = if (first == last) {
    localizedNumber(first)
} else {
    stringResource(R.string.reader_ayah_range, localizedNumber(first), localizedNumber(last))
}

private const val LARGE_TEXT_ACTIONS_PER_ROW = 2
