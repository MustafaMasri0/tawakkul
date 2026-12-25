package com.tawakkul.core.data

import com.tawakkul.core.prayertimes.Timetable
import kotlinx.coroutines.flow.Flow

interface TimetableRepository {
    val timetable: Flow<Timetable?>
}
