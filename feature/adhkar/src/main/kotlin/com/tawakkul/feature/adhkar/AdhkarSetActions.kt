package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings

internal class AdhkarSetActions(
    val onBack: () -> Unit = {},
    val onCount: (Int) -> Unit = {},
    val onMoveTo: (Int) -> Unit = {},
    val onMarkDone: (Boolean) -> Unit = {},
    val onClose: () -> Unit = {},
    val onContinue: (AdhkarSet) -> Unit = {},
    val onQuestionShown: () -> Unit = {},
    val onReminderAnswer: (Boolean) -> Unit = {},
    val onSleepOfferShown: () -> Unit = {},
    val onSleepAnswer: (Boolean) -> Unit = {},
    val onSleepOfferClosed: () -> Unit = {},
    val passages: PassageActions = PassageActions(),
    val onSettingsChange: ((AdhkarSettings) -> AdhkarSettings) -> Unit = {},
    val onFavorite: (dhikr: Int, isFavorite: Boolean) -> Unit = { _, _ -> },
)
