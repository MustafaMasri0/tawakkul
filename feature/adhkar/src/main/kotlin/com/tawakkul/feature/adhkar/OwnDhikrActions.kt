package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.AdhkarSettings

internal class OwnDhikrActions(
    val onBack: () -> Unit = {},
    val onCount: () -> Unit = {},
    val onSetTimes: (Int) -> Unit = {},
    val onEdit: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onSettingsChange: ((AdhkarSettings) -> AdhkarSettings) -> Unit = {},
)
