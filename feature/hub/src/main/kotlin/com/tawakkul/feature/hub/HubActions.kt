package com.tawakkul.feature.hub

import androidx.compose.runtime.Immutable
import com.tawakkul.core.model.Prayer

@Immutable
internal data class HubActions(
    val onBack: () -> Unit = {},
    val onUseLocation: () -> Unit = {},
    val onChooseCity: () -> Unit = {},
    val onAnswerAdhan: (Boolean) -> Unit = {},
    val onOpenAlerts: (Prayer) -> Unit = {},
    val onOpenQibla: () -> Unit = {},
    val onOpenMonth: () -> Unit = {},
    val onContinueReading: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)
