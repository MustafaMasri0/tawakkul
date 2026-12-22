package com.tawakkul.feature.adhkar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.component.PlaceholderScreen
import com.tawakkul.core.navigation.AdhkarRoute
import com.tawakkul.core.navigation.panelEntry

fun EntryProviderScope<NavKey>.adhkarEntry(onBack: () -> Unit) {
    panelEntry<AdhkarRoute> {
        AdhkarScreen(onBack = onBack)
    }
}

@Composable
internal fun AdhkarScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.adhkar_adhkar_title),
        onBack = onBack,
        modifier = modifier,
    )
}
