package com.tawakkul.core.testing

import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.data.PrayerSettingsRepository
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Timetable
import kotlinx.coroutines.flow.combine

class FakeTimetableRepository(
    places: PlaceRepository,
    settings: PrayerSettingsRepository = FakePrayerSettingsRepository(),
    iqama: IqamaTimes = IqamaTimes.None,
) : TimetableRepository {
    override val timetable = combine(places.place, settings.settings) { place, chosen ->
        place?.let { Timetable(it, chosen, iqama) }
    }
}
