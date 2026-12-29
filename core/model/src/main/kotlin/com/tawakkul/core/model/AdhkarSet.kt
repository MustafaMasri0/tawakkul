package com.tawakkul.core.model

enum class AdhkarSet { Morning, Evening, AfterPrayer, Sleep }

data class SetDhikr(val dhikr: Dhikr, val prayers: Set<Prayer> = Prayer.entries.toSet())
