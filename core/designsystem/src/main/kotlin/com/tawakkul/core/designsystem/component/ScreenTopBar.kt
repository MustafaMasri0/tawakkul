package com.tawakkul.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import com.tawakkul.core.designsystem.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    field: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val panel = LocalPanelBar.current
    TopAppBar(
        title = { field?.invoke() ?: Title(title, subtitle) },
        navigationIcon = {
            if (onBack != null && panel?.showsBack != false) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.designsystem_ic_arrow_back),
                        contentDescription = stringResource(R.string.designsystem_back),
                    )
                }
            }
        },
        actions = {
            actions()
            if (panel != null) ClosePanelButton(panel)
        },
        modifier = modifier,
    )
}

@Composable
private fun Title(title: String, subtitle: String?) {
    if (subtitle == null) {
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        return
    }
    val style = MaterialTheme.typography
    val density = LocalDensity.current
    val twoLinesFit = Density(density.density, density.fontScale.coerceAtMost(LARGEST_TWO_LINE_SCALE))
    CompositionLocalProvider(LocalDensity provides twoLinesFit) {
        Column {
            Text(title, autoSize = style.titleLarge.shrinking(), maxLines = 1, style = style.titleLarge)
            Text(
                text = subtitle,
                autoSize = style.bodyMedium.shrinking(),
                maxLines = 1,
                style = style.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun TextStyle.shrinking() = TextAutoSize.StepBased(minFontSize = fontSize * SMALLEST, maxFontSize = fontSize)

@Composable
fun ClosePanelButton(panel: PanelBar, modifier: Modifier = Modifier) {
    IconButton(onClick = panel.onClose, modifier = modifier) {
        Icon(
            painter = painterResource(R.drawable.designsystem_ic_close),
            contentDescription = stringResource(R.string.designsystem_close_panel),
        )
    }
}

private const val SMALLEST = 0.6f
private const val LARGEST_TWO_LINE_SCALE = 1.2f
