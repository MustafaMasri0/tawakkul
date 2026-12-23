package com.tawakkul.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata

enum class Pane { Reader, Panel }

object PaneKey : NavMetadataKey<Pane>

fun EntryProviderScope<NavKey>.readerPaneEntry(content: @Composable (ReaderRoute) -> Unit) {
    entry<ReaderRoute>(
        clazzContentKey = { "reader-${it.jump}" },
        metadata = metadata { put(PaneKey, Pane.Reader) },
        content = content,
    )
}

inline fun <reified K : PanelRoute> EntryProviderScope<NavKey>.panelEntry(
    noinline contentKey: (K) -> Any = { it.toString() },
    noinline content: @Composable (K) -> Unit,
) {
    entry<K>(clazzContentKey = contentKey, metadata = metadata { put(PaneKey, Pane.Panel) }, content = content)
}
