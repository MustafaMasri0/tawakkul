package com.tawakkul.feature.prayer

import com.tawakkul.core.model.AlertProblem

internal class SilentModeActions(
    val onBack: () -> Unit = {},
    val onOpenCity: () -> Unit = {},
    val onTurn: (Boolean) -> Unit = {},
    val onAllow: () -> Unit = {},
    val onAllowExact: () -> Unit = {},
    val onMinutesChange: (Int) -> Unit = {},
)

internal class AlertHealthActions(
    val onBack: () -> Unit = {},
    val onFix: (AlertProblem) -> Unit = {},
    val onOpenApp: () -> Unit = {},
)
