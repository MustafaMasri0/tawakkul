package com.tawakkul.feature.reader

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.layout.WindowLayout
import com.tawakkul.core.designsystem.layout.windowLayout
import com.tawakkul.core.navigation.PanelContent
import com.tawakkul.core.navigation.SidePanel

@Composable
internal fun panelSpace(): Dp = dimensionResource(DesignR.dimen.designsystem_panel_width) +
    dimensionResource(DesignR.dimen.designsystem_panel_margin)

@Composable
internal fun Modifier.besidePanel(open: Boolean): Modifier {
    val space by animateDpAsState(
        targetValue = if (open) panelSpace() else 0.dp,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
    val padding = PaddingValues(end = space.coerceAtLeast(0.dp))
    return padding(padding).consumeWindowInsets(padding)
}

@Composable
internal fun SidePanel?.openSheetHeight(): Int {
    val sheet = this?.takeIf { it.isOpen && windowLayout() == WindowLayout.BottomSheet } ?: return 0
    val status = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val kept = status + readerBarHeight() + dimensionResource(R.dimen.reader_least_readable)
    val most = LocalWindowInfo.current.containerSize.height - with(LocalDensity.current) { kept.roundToPx() }
    return sheet.sheetHeight.coerceIn(0, most.coerceAtLeast(0))
}

@Composable
internal fun VerseActionsBeside(panel: SidePanel, content: @Composable () -> Unit) {
    val actions by rememberUpdatedState(content)
    DisposableEffect(panel) {
        panel.show(
            PanelContent(VERSE_ACTIONS) {
                Box(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(top = dimensionResource(R.dimen.reader_verse_sheet_padding)),
                ) { actions() }
            },
        )
        onDispose(panel::hide)
    }
}

@Composable
internal fun ReadableWidth(padding: PaddingValues, content: @Composable (PaddingValues) -> Unit) {
    val widest = dimensionResource(R.dimen.reader_text_max_width)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val margin = ((maxWidth - widest) / 2).coerceAtLeast(0.dp)
        content(
            PaddingValues(
                start = margin,
                top = padding.calculateTopPadding(),
                end = margin,
                bottom = padding.calculateBottomPadding(),
            ),
        )
    }
}

private const val VERSE_ACTIONS = "verse-actions"
