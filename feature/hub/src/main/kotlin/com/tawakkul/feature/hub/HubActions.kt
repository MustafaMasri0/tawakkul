package com.tawakkul.feature.hub

import androidx.compose.runtime.Immutable

@Immutable
internal data class HubActions(
    val onBack: () -> Unit = {},
    val onUseLocation: () -> Unit = {},
    val onChooseCity: () -> Unit = {},
    val onOpenQibla: () -> Unit = {},
    val onOpenMonth: () -> Unit = {},
    val onContinueReading: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)
