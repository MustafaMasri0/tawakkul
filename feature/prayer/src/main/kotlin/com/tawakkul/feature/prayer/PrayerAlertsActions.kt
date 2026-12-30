package com.tawakkul.feature.prayer

import androidx.compose.runtime.Immutable
import com.tawakkul.core.model.PrayerSound

@Immutable
internal data class PrayerAlertsActions(
    val onBack: () -> Unit = {},
    val onSoundChange: (PrayerSound) -> Unit = {},
    val onOpenVoices: () -> Unit = {},
    val onToggleSample: () -> Unit = {},
    val onPlayOnSilentChange: (Boolean) -> Unit = {},
    val onReminderChange: (Boolean) -> Unit = {},
    val onReminderMinutesChange: (Int) -> Unit = {},
    val onIqamaReminderChange: (Boolean) -> Unit = {},
    val onAdhkarReminderChange: (Boolean) -> Unit = {},
    val onOpenIqama: () -> Unit = {},
    val onOpenCalculation: () -> Unit = {},
)
