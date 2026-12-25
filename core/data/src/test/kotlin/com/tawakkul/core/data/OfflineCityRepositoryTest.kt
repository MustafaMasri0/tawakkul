package com.tawakkul.core.data

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.prayertimes.Coordinates
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineCityRepositoryTest {
    private val cities = OfflineCityRepository(ApplicationProvider.getApplicationContext(), Dispatchers.IO)

    @Test
    fun findsACityHoweverItIsTyped() = runTest {
        val typed = mapOf(
            "amman" to "Amman",
            "عمان" to "Amman",
            "عمّان" to "Amman",
            "mecca" to "Makkah",
            "مكة" to "Makkah",
            "مكه" to "Makkah",
            "المدينة المنورة" to "Madinah",
            "رياض" to "Riyadh",
            "الدوحه" to "Doha",
            "london" to "London",
            "istanbul" to "Istanbul",
            "إسطنبول" to "Istanbul",
            "sao paulo" to "São Paulo",
            "  Cairo " to "Cairo",
        )

        assertEquals(typed, typed.mapValues { (query, _) -> cities.search(query).firstOrNull()?.nameEnglish })
    }

    @Test
    fun putsWholeNamesBeforeLongerOnes() = runTest {
        val found = cities.search("van").map { it.nameEnglish }

        assertEquals("Van", found.first())
        assertTrue("Vancouver" in found)
    }

    @Test
    fun findsNothingForNonsense() = runTest {
        assertTrue(cities.search("qqqqzz").isEmpty())
        assertTrue(cities.search(" !").isEmpty())
    }

    @Test
    fun namesTheNearestCityWithItsCountryAndZone() = runTest {
        val city = cities.nearest(Coordinates(25.29, 51.53))

        assertEquals("Doha", city.nameEnglish)
        assertEquals("QA", city.country)
        assertEquals(ZoneId.of("Asia/Qatar"), city.zone)
    }

    @Test
    fun jerusalemIsShownWithoutACountry() = runTest {
        val city = cities.search("القدس").first()

        assertEquals("Jerusalem", city.nameEnglish)
        assertEquals("", city.country)
    }
}
