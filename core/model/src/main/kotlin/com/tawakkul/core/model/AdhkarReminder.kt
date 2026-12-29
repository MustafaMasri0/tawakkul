package com.tawakkul.core.model

enum class AdhkarReminder(val set: AdhkarSet) {
    Morning(AdhkarSet.Morning),
    Evening(AdhkarSet.Evening),
    AfterDhuhr(AdhkarSet.AfterPrayer),
    AfterMaghrib(AdhkarSet.AfterPrayer),
    AfterIsha(AdhkarSet.AfterPrayer),
    EveningUnfinished(AdhkarSet.Evening),
    Sleep(AdhkarSet.Sleep),
    ;

    val isTiedToAPrayer: Boolean get() = this != Sleep

    companion object {
        val AroundTheDay = setOf(Morning, Evening)

        fun after(prayer: Prayer): AdhkarReminder = when (prayer) {
            Prayer.Fajr -> Morning
            Prayer.Dhuhr -> AfterDhuhr
            Prayer.Asr -> Evening
            Prayer.Maghrib -> AfterMaghrib
            Prayer.Isha -> AfterIsha
        }
    }
}
