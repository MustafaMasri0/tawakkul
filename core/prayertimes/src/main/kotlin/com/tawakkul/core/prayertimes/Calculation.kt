package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer

enum class CalculationMethod {
    MuslimWorldLeague,
    NorthAmerica,
    Egyptian,
    UmmAlQura,
    Karachi,
    Gulf,
    Kuwait,
    Qatar,
    Singapore,
    Turkey,
    MoonsightingCommittee,
    Tehran,
    Jafari,
    France,
    Russia,
}

enum class AsrRule { Standard, Hanafi }

enum class FarNorthRule { MiddleOfTheNight, SeventhOfTheNight, TwilightAngle }

data class Calculation(
    val method: CalculationMethod,
    val asr: AsrRule = AsrRule.Standard,
    val farNorth: FarNorthRule? = null,
    val minutes: Map<Prayer, Int> = emptyMap(),
    val hijriDays: Int = 0,
) {
    companion object {
        fun forCountry(country: String): Calculation = Calculation(
            method = Methods[country] ?: CalculationMethod.MuslimWorldLeague,
            asr = if (country in HanafiCountries) AsrRule.Hanafi else AsrRule.Standard,
        )

        private val Methods = mapOf(
            "SA" to CalculationMethod.UmmAlQura,
            "EG" to CalculationMethod.Egyptian,
            "PK" to CalculationMethod.Karachi,
            "IN" to CalculationMethod.Karachi,
            "BD" to CalculationMethod.Karachi,
            "AF" to CalculationMethod.Karachi,
            "MY" to CalculationMethod.Karachi,
            "AE" to CalculationMethod.Gulf,
            "KW" to CalculationMethod.Kuwait,
            "QA" to CalculationMethod.Qatar,
            "SG" to CalculationMethod.Singapore,
            "ID" to CalculationMethod.Singapore,
            "BN" to CalculationMethod.Singapore,
            "TR" to CalculationMethod.Turkey,
            "IR" to CalculationMethod.Tehran,
            "FR" to CalculationMethod.France,
            "RU" to CalculationMethod.Russia,
            "US" to CalculationMethod.NorthAmerica,
            "CA" to CalculationMethod.NorthAmerica,
            "GB" to CalculationMethod.MoonsightingCommittee,
            "IE" to CalculationMethod.MoonsightingCommittee,
        )

        private val HanafiCountries = setOf("PK", "IN", "BD", "AF", "UZ", "KZ", "KG", "TJ", "TM")
    }
}
