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
            "الخرطوم" to "Khartoum",
            "Al Khobar" to "Khobar",
            "Al Taif" to "Ta'if",
            "أبو ظبي" to "Abu Dhabi",
            "Abudhabi" to "Abu Dhabi",
            "كوالا لمبور" to "Kuala Lumpur",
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
        val city = cities.nearest(Coordinates(25.29, 51.53), ZoneId.of("Asia/Qatar"))

        assertEquals("Doha", city.nameEnglish)
        assertEquals("QA", city.country)
        assertEquals(ZoneId.of("Asia/Qatar"), city.zone)
    }

    @Test
    fun nearABorderTheCityIsInThePhonesCountry() = runTest {
        val valenca = cities.nearest(Coordinates(42.03, -8.64), ZoneId.of("Europe/Lisbon"))
        val vilaReal = cities.nearest(Coordinates(37.19, -7.42), ZoneId.of("Europe/Lisbon"))
        val taba = cities.nearest(Coordinates(29.49, 34.90), ZoneId.of("Africa/Cairo"))

        assertEquals(listOf("PT", "PT", "EG"), listOf(valenca, vilaReal, taba).map { it.country })
        assertEquals(ZoneId.of("Europe/Lisbon"), valenca.zone)
    }

    @Test
    fun theNearestCityStaysWhenThePhonesZoneSaysLittle() = runTest {
        val phones = mapOf(
            "Ramallah" to (Coordinates(31.90, 35.20) to "Asia/Jerusalem"),
            "Jerusalem" to (Coordinates(31.77, 35.22) to "Asia/Jerusalem"),
            "Pristina" to (Coordinates(42.67, 21.17) to "Europe/Belgrade"),
            "Detroit" to (Coordinates(42.33, -83.05) to "America/New_York"),
            "Amman" to (Coordinates(31.96, 35.95) to "GMT+03:00"),
            "Dubai" to (Coordinates(25.08, 55.31) to "Europe/London"),
        )

        assertEquals(
            phones.keys.toList(),
            phones.values.map { (here, zone) -> cities.nearest(here, ZoneId.of(zone)).nameEnglish },
        )
    }

    @Test
    fun jerusalemIsShownWithoutACountry() = runTest {
        val city = cities.search("القدس").first()

        assertEquals("Jerusalem", city.nameEnglish)
        assertEquals("", city.country)
    }
}
