package com.tawakkul.feature.prayer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.PlaceholderScreen
import com.tawakkul.core.navigation.QiblaRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.qiblaEntry(onBack: () -> Unit) {
    panelEntry<QiblaRoute> {
        QiblaScreen(onBack = onBack)
    }
}

@Composable
internal fun QiblaScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.prayer_qibla_title),
        onBack = onBack,
        modifier = modifier,
    )
}
