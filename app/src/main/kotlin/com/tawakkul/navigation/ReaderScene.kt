package com.tawakkul.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.tawakkul.core.designsystem.component.PanelBar
import com.tawakkul.core.designsystem.layout.WindowLayout
import com.tawakkul.core.navigation.Pane
import com.tawakkul.core.navigation.PaneKey
import com.tawakkul.core.navigation.PanelContent
import com.tawakkul.core.navigation.SidePanel

internal class ReaderSceneStrategy(private val layout: WindowLayout, private val panel: SidePanel) :
    SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val features = entries.takeLastWhile { it.metadata[PaneKey] == Pane.Panel }
        val reader = entries.getOrNull(entries.lastIndex - features.size)
        if (layout == WindowLayout.Compact || reader?.metadata[PaneKey] != Pane.Reader) return null
        return ReaderScene(
            reader = reader,
            feature = features.lastOrNull(),
            featureCount = features.size,
            previousEntries = entries.dropLast(1),
            layout = layout,
            panel = panel,
        )
    }
}

internal data class ReaderScene(
    val reader: NavEntry<NavKey>,
    val feature: NavEntry<NavKey>?,
    val featureCount: Int,
    override val previousEntries: List<NavEntry<NavKey>>,
    val layout: WindowLayout,
    val panel: SidePanel,
) : Scene<NavKey> {
    override val key: Any = reader.contentKey

    override val entries: List<NavEntry<NavKey>> = listOfNotNull(reader, feature)

    override val metadata: Map<String, Any> get() = reader.metadata

    override val content: @Composable () -> Unit = {
        val bar = PanelBar(showsBack = featureCount > 1, onClose = panel::close)
        val opened = feature?.let { panelContentOf(it, bar) }
        PanelTheme(panel.readingMode) {
            if (layout == WindowLayout.SidePanel) {
                PanelBeside(panel.readerContent ?: opened) { reader.Content() }
            } else {
                PanelBelow(opened, onClose = panel::close, onHeight = { panel.sheetHeight = it }) { reader.Content() }
            }
        }
    }
}

private fun panelContentOf(entry: NavEntry<NavKey>, bar: PanelBar) =
    PanelContent(entry.contentKey) { FeaturePanel(bar) { entry.Content() } }
