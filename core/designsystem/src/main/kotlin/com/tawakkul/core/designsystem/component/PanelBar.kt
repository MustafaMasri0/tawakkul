package com.tawakkul.core.designsystem.component

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class PanelBar(val showsBack: Boolean, val onClose: () -> Unit)

@Suppress("ComposeCompositionLocalUsage")
val LocalPanelBar = staticCompositionLocalOf<PanelBar?> { null }
