package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.countOf
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.OwnDhikr

@Composable
internal fun OwnDhikrListScreen(
    dhikr: List<OwnDhikr>?,
    onOpen: (OwnDhikr) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val margin = dimensionResource(R.dimen.adhkar_margin)
    Scaffold(
        modifier = modifier,
        topBar = { ScreenTopBar(title = stringResource(R.string.adhkar_own), onBack = onBack) },
        floatingActionButton = { AddButton(onAdd) },
    ) { padding ->
        if (dhikr == null) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(
                start = margin,
                top = margin,
                end = margin,
                bottom = dimensionResource(R.dimen.adhkar_above_button),
            ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            if (dhikr.isEmpty()) {
                item {
                    EmptyMessage(
                        icon = R.drawable.adhkar_ic_add_circle,
                        title = stringResource(R.string.adhkar_no_own),
                        body = stringResource(R.string.adhkar_no_own_hint),
                    )
                }
            }
            itemsIndexed(dhikr, key = { _, own -> own.id }) { index, own ->
                DhikrRow(plain(own.text), own.progress(), index, dhikr.size, onClick = { onOpen(own) })
            }
        }
    }
}

@Composable
private fun AddButton(onAdd: () -> Unit) {
    val label = stringResource(R.string.adhkar_add)
    val flat = dimensionResource(R.dimen.adhkar_flat)
    ExtendedFloatingActionButton(
        onClick = onAdd,
        icon = { Icon(painterResource(R.drawable.adhkar_ic_add), contentDescription = label) },
        text = { Text(label) },
        elevation = FloatingActionButtonDefaults.elevation(flat, flat, flat, flat),
    )
}

@Composable
private fun OwnDhikr.progress(): String {
    val target = target
    return when {
        target == null && times == 0 -> stringResource(R.string.adhkar_free_counter)
        target == null -> stringResource(R.string.adhkar_free_counter_at, localizedNumber(times))
        times == 0 -> pluralStringResource(R.plurals.adhkar_times, target, localizedNumber(target))
        else -> countOf(times, target)
    }
}
