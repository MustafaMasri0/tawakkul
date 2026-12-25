package com.tawakkul.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.LocalPanelBar
import com.tawakkul.core.designsystem.component.PanelBar
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.navigation.PanelContent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
internal fun PanelTheme(readingMode: ReadingMode?, content: @Composable () -> Unit) {
    val systemMode = if (isSystemInDarkTheme()) ReadingMode.Dark else ReadingMode.Light
    TawakkulTheme(readingMode = readingMode ?: systemMode, content = content)
}

@Composable
internal fun PanelBeside(panel: PanelContent?, reader: @Composable () -> Unit) {
    val latest by rememberUpdatedState(panel)
    val resize = MaterialTheme.motionScheme.defaultEffectsSpec<IntSize>()
    Box(Modifier.fillMaxSize()) {
        reader()
        AnimatedContent(
            targetState = panel?.key,
            transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform { _, _ -> resize } },
            modifier = Modifier.align(Alignment.TopEnd),
        ) { key ->
            var shown by remember { mutableStateOf(latest) }
            latest?.takeIf { it.key == key }?.let { current -> SideEffect { shown = current } }
            shown?.takeIf { it.key == key }?.let { PanelSurface(it.content) } ?: Spacer(Modifier.fillMaxHeight())
        }
    }
}

@Composable
private fun PanelSurface(content: @Composable () -> Unit) {
    val width = dimensionResource(DesignR.dimen.designsystem_panel_width)
    val margin = dimensionResource(DesignR.dimen.designsystem_panel_margin)
    val insets = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    val gap = PaddingValues(
        end = margin,
        bottom = dimensionResource(DesignR.dimen.designsystem_panel_bottom),
    )
    Box(
        Modifier
            .requiredWidth(width + margin)
            .fillMaxHeight()
            .windowInsetsPadding(insets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
            .consumeWindowInsets(insets.only(WindowInsetsSides.Start))
            .padding(gap)
            .consumeWindowInsets(gap),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxSize().semantics { isTraversalGroup = true },
        ) { content() }
    }
}

@Composable
internal fun FeaturePanel(bar: PanelBar, content: @Composable () -> Unit) {
    val panelColor = MaterialTheme.colorScheme.surfaceContainerLow
    MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(background = panelColor, surface = panelColor)) {
        CompositionLocalProvider(LocalPanelBar provides bar, content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PanelBelow(
    panel: PanelContent?,
    onClose: () -> Unit,
    onHeight: (Int) -> Unit,
    reader: @Composable () -> Unit,
) {
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val close by rememberUpdatedState(onClose)
    var height by remember { mutableIntStateOf(0) }
    var shown by remember { mutableStateOf(panel) }
    SideEffect { if (panel != null) shown = panel }
    LaunchedEffect(panel != null) {
        if (panel != null) {
            launch { sheet.expand() }.join()
            snapshotFlow { sheet.currentValue == SheetValue.Hidden && sheet.requireOffset() >= height }.first { it }
            close()
        } else {
            sheet.hide()
            shown = null
        }
    }
    BottomSheetScaffold(
        scaffoldState = rememberBottomSheetScaffoldState(sheet),
        modifier = Modifier.onSizeChanged { height = it.height },
        sheetPeekHeight = 0.dp,
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetShadowElevation = 0.dp,
        sheetDragHandle = null,
        sheetSwipeEnabled = panel != null,
        sheetContent = {
            Column(Modifier.onSizeChanged { onHeight(it.height) }) {
                SheetHandle(onDismiss = { scope.launch { sheet.hide() } }, Modifier.align(Alignment.CenterHorizontally))
                Box(
                    Modifier
                        .imePadding()
                        .height(dimensionResource(DesignR.dimen.designsystem_panel_sheet_height))
                        .consumeWindowInsets(WindowInsets.statusBars),
                ) { shown?.content?.invoke() }
            }
        },
    ) { reader() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetHandle(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(DesignR.string.designsystem_close_panel)
    Box(
        modifier
            .clickable(onClickLabel = label, onClick = onDismiss)
            .semantics {
                dismiss(label) {
                    onDismiss()
                    true
                }
            },
    ) { BottomSheetDefaults.DragHandle() }
}
