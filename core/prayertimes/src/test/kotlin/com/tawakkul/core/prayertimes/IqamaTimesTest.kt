package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class IqamaTimesTest {
    private val today = LocalDate.parse("2026-12-25")

    @Test
    fun theShippedFileIsValid() {
        val shipped = IqamaTimes.parse(File("../../data/iqama.json").readText())

        assertEquals(listOf(25, 20, 20, 10, 20), shipped.ruleFor("SA", today)?.inOrder())
        assertEquals(listOf(25, 20, 25, 10, 20), shipped.ruleFor("QA", today)?.inOrder())
        assertEquals(IqamaRule(minutes = null, khutbah = LocalTime.of(12, 45)), shipped.ruleFor("AE", today))
        assertNull(shipped.ruleFor("JO", today))
    }

    @Test
    fun aDatedPeriodWinsWhileItLasts() {
        val times = IqamaTimes.parse(
            file(
                entry(isha = 20),
                entry(isha = 15, extra = """"from": "2027-02-08", "to": "2027-03-09","""),
            ),
        )

        fun isha(date: String) = times.ruleFor("SA", LocalDate.parse(date))?.minutes?.get(Prayer.Isha)

        assertEquals(20, isha("2027-02-07"))
        assertEquals(15, isha("2027-02-08"))
        assertEquals(15, isha("2027-03-09"))
        assertEquals(20, isha("2027-03-10"))
    }

    @Test
    fun aBrokenFileIsRefused() {
        val broken = listOf(
            "not json",
            """{"countries": [${entry()}]}""",
            file(entry()).dropLast(3),
            """{"updated": "2026-12-25", "countries": [{"country": "SA", "source": "https://example.com"}]}""",
            file(entry(isha = 0)),
            file(entry(isha = 200)),
            file(entry(country = "Saudi")),
            file(entry(source = "a friend")),
            file(entry(extra = """"from": "soon",""")),
            file(entry(extra = """"from": "2027-03-09", "to": "2027-02-08",""")),
            file(entry(extra = """"khutbah": "20:00",""")),
        )

        broken.forEach { assertThrows(it, IllegalArgumentException::class.java) { IqamaTimes.parse(it) } }
    }

    private fun IqamaRule.inOrder() = Prayer.entries.map { minutes?.get(it) }

    private fun file(vararg entries: String) = """{"updated": "2026-12-25", "countries": [${entries.joinToString()}]}"""

    private fun entry(
        country: String = "SA",
        isha: Int = 20,
        source: String = "https://example.com",
        extra: String = "",
    ) = """{"country": "$country", $extra "source": "$source",
        "iqama": {"fajr": 25, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": $isha}}"""
}
