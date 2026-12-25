package com.tawakkul.feature.prayer

import androidx.compose.runtime.Immutable
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.navigation.CalculationChoice
import com.tawakkul.core.prayertimes.AsrRule
import com.tawakkul.core.prayertimes.CalculationMethod
import com.tawakkul.core.prayertimes.FarNorthRule
import java.time.LocalTime

@Immutable
internal data class CalculationActions(
    val onBack: () -> Unit = {},
    val onOpenCity: () -> Unit = {},
    val onOpenChoice: (CalculationChoice) -> Unit = {},
    val onMoveAdhan: (Prayer, Int) -> Unit = { _, _ -> },
    val onMoveHijri: (Int) -> Unit = {},
)

@Immutable
internal data class ChoiceActions(
    val onBack: () -> Unit = {},
    val onChooseMethod: (CalculationMethod?) -> Unit = {},
    val onChooseAsr: (AsrRule?) -> Unit = {},
    val onChooseFarNorth: (FarNorthRule?) -> Unit = {},
)

@Immutable
internal data class IqamaActions(
    val onBack: () -> Unit = {},
    val onOpenCity: () -> Unit = {},
    val onUseMosque: (Prayer, Boolean) -> Unit = { _, _ -> },
    val onMinutesChange: (Prayer, Int) -> Unit = { _, _ -> },
    val onKhutbahChange: (LocalTime?) -> Unit = {},
)
