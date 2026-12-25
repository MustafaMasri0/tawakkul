package com.tawakkul.core.testing

import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.data.PrayerTimesRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakePrayerTimesRepository(times: PrayerTimes = PrayerTimes.NoPlace) : PrayerTimesRepository {
    override val prayerTimes = MutableStateFlow(times)
}
