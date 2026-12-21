package com.tawakkul.feature.reader

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.navigation.LiveState

@Composable
internal fun ReaderTopBar(
    surah: SurahProgress,
    juz: Int,
    page: Int,
    onOpenContents: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = if (isArabicUi()) surah.nameArabic else surah.nameEnglish
    val pageText = localizedNumber(page)
    val progressText = if (surah.pagesLeft == 0) {
        stringResource(R.string.reader_last_page)
    } else {
        pluralStringResource(R.plurals.reader_pages_left, surah.pagesLeft, localizedNumber(surah.pagesLeft))
    }
    val titleDescription = stringResource(R.string.reader_open_contents, name, pageText, progressText)
    Surface(color = TawakkulTheme.pageColors.paper, modifier = modifier.fillMaxWidth()) {
        Column {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBarsIgnoringVisibility))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(dimensionResource(R.dimen.reader_bar_height))
                    .padding(horizontal = dimensionResource(R.dimen.reader_bar_padding)),
            ) {
                Surface(
                    onClick = onOpenContents,
                    color = TawakkulTheme.pageColors.paper,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(dimensionResource(R.dimen.reader_title_height))
                        .semantics(mergeDescendants = true) { contentDescription = titleDescription },
                ) {
                    SurahTitle(name, juz, pageText, progressText, surah.fraction)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painter = painterResource(DesignR.drawable.designsystem_ic_text_fields),
                        contentDescription = stringResource(R.string.reader_reading_settings),
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(
                        painter = painterResource(DesignR.drawable.designsystem_ic_search),
                        contentDescription = stringResource(R.string.reader_search),
                    )
                }
            }
        }
    }
}

@Composable
private fun SurahTitle(name: String, juz: Int, page: String, progressText: String, fraction: Float) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .padding(horizontal = dimensionResource(R.dimen.reader_title_padding))
            .clearAndSetSemantics {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(dimensionResource(R.dimen.reader_title_gap)))
            Text(
                text = stringResource(R.string.reader_juz_page, localizedNumber(juz), page),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_expand_more),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = progressText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .padding(top = dimensionResource(R.dimen.reader_progress_gap))
                .width(dimensionResource(R.dimen.reader_progress_width)),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ReaderBottomControls(
    liveState: LiveState?,
    backToPage: Int?,
    pageBookmarked: Boolean,
    onTogglePageBookmark: () -> Unit,
    onBackToPage: (Int) -> Unit,
    onOpenHub: () -> Unit,
    onOpenLive: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_chip_gap)),
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = dimensionResource(R.dimen.reader_toolbar_bottom)),
    ) {
        if (backToPage != null) {
            AssistChip(
                onClick = { onBackToPage(backToPage) },
                label = { Text(stringResource(R.string.reader_back_to_page, localizedNumber(backToPage))) },
                shape = MaterialTheme.shapes.extraLarge,
                border = null,
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            )
        }
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            expandedShadowElevation = 0.dp,
        ) {
            PageBookmarkButton(pageBookmarked, onTogglePageBookmark)
            if (liveState == null) {
                FilledTonalIconButton(onClick = onOpenHub) { HubIcon() }
            } else {
                LivePill(liveState, onOpenHub, onOpenLive)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LivePill(liveState: LiveState, onOpenHub: () -> Unit, onOpenLive: (NavKey) -> Unit) {
    SplitButtonLayout(
        leadingButton = {
            SplitButtonDefaults.TonalLeadingButton(
                onClick = { onOpenLive(liveState.destination) },
                modifier = Modifier.widthIn(max = dimensionResource(R.dimen.reader_pill_width)),
            ) {
                Text(liveState.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        trailingButton = {
            SplitButtonDefaults.TonalTrailingButton(checked = false, onCheckedChange = { onOpenHub() }) {
                HubIcon()
            }
        },
    )
}

@Composable
private fun PageBookmarkButton(bookmarked: Boolean, onToggle: () -> Unit) {
    IconToggleButton(checked = bookmarked, onCheckedChange = { onToggle() }) {
        Icon(
            painter = painterResource(
                if (bookmarked) R.drawable.reader_ic_bookmark_filled else R.drawable.reader_ic_bookmark,
            ),
            contentDescription = stringResource(R.string.reader_bookmark_page),
        )
    }
}

@Composable
private fun HubIcon() {
    Icon(
        painter = painterResource(DesignR.drawable.designsystem_ic_apps),
        contentDescription = stringResource(R.string.reader_open_hub),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageColourSheet(
    selected: PageColour,
    onSelect: (PageColour) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_sheet_gap)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimensionResource(R.dimen.reader_sheet_padding))
                .padding(bottom = dimensionResource(R.dimen.reader_sheet_padding)),
        ) {
            Text(stringResource(R.string.reader_page_colour), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                PageColour.entries.forEachIndexed { index, colour ->
                    SegmentedButton(
                        selected = colour == selected,
                        onClick = { onSelect(colour) },
                        shape = SegmentedButtonDefaults.itemShape(index, PageColour.entries.size),
                        label = { Text(stringResource(colour.label), maxLines = 1) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.reader_page_colour_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val PageColour.label: Int
    get() = when (this) {
        PageColour.Automatic -> R.string.reader_page_colour_automatic
        PageColour.Light -> R.string.reader_page_colour_light
        PageColour.Sepia -> R.string.reader_page_colour_sepia
        PageColour.Night -> R.string.reader_page_colour_night
    }

@Composable
internal fun ReaderWindowEffects(barsVisible: Boolean, darkPage: Boolean, keepScreenOn: Boolean) {
    val activity: Activity? = LocalActivity.current
    val view = LocalView.current
    DisposableEffect(activity, view, barsVisible, darkPage) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val lightStatusBars = controller?.isAppearanceLightStatusBars
        val lightNavigationBars = controller?.isAppearanceLightNavigationBars
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.isAppearanceLightStatusBars = !darkPage
        controller?.isAppearanceLightNavigationBars = !darkPage
        if (barsVisible) {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            lightStatusBars?.let { controller.isAppearanceLightStatusBars = it }
            lightNavigationBars?.let { controller.isAppearanceLightNavigationBars = it }
        }
    }
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
internal fun isArabicUi(): Boolean = LocalConfiguration.current.locales[0].language == ARABIC

private const val ARABIC = "ar"
