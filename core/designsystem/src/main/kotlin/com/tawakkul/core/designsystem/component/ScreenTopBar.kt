package com.tawakkul.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.tawakkul.core.designsystem.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    field: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val panel = LocalPanelBar.current
    TopAppBar(
        title = { field?.invoke() ?: Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
fun ClosePanelButton(panel: PanelBar, modifier: Modifier = Modifier) {
    IconButton(onClick = panel.onClose, modifier = modifier) {
        Icon(
            painter = painterResource(R.drawable.designsystem_ic_close),
            contentDescription = stringResource(R.string.designsystem_close_panel),
        )
    }
}
