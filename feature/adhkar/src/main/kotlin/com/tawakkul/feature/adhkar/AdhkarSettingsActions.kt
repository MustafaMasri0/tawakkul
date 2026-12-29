package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings

internal class AdhkarSettingsActions(
    val onBack: () -> Unit = {},
    val onReminderChange: (AdhkarReminder, Boolean) -> Unit = { _, _ -> },
    val onSettingsChange: ((AdhkarSettings) -> AdhkarSettings) -> Unit = {},
    val onAllowNotifications: () -> Unit = {},
    val onChooseCity: () -> Unit = {},
)
