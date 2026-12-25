package com.tawakkul.core.data

import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.prayertimes.Timetable
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

internal class OfflineTimetableRepository @Inject constructor(
    places: PlaceRepository,
    settings: PrayerSettingsRepository,
    iqama: IqamaFile,
    @IoDispatcher dispatcher: CoroutineDispatcher,
) : TimetableRepository {
    override val timetable: Flow<Timetable?> = combine(
        places.place.distinctUntilChanged(),
        settings.settings.distinctUntilChanged(),
        iqama.times,
    ) { place, chosen, published -> place?.let { Timetable(it, chosen, published) } }.flowOn(dispatcher)
}
