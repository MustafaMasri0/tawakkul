package com.tawakkul.core.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.Prayer
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IqamaFileTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private var answer: () -> String = { throw IOException("offline") }

    @Test
    fun aNewerFileReplacesTheShippedOneAndStays() = runTest {
        val file = iqamaFile()
        assertEquals(SHIPPED, file.isha())

        answer = { json(isha = 35) }
        assertTrue(file.refresh())

        assertEquals(35, file.isha())
        assertEquals(35, iqamaFile().isha())
    }

    @Test
    fun aFailedDownloadKeepsTheLastGoodCopy() = runTest {
        answer = { json(isha = 35) }
        iqamaFile().refresh()

        answer = { throw IOException("offline") }
        val file = iqamaFile()

        assertFalse(file.refresh())
        assertEquals(35, file.isha())
    }

    @Test
    fun aBrokenDownloadKeepsTheLastGoodCopy() = runTest {
        val file = iqamaFile()
        val broken = listOf("", "<html>Sign in to Wi-Fi</html>", json(isha = 35).dropLast(4), json(isha = 500))

        broken.forEach {
            answer = { it }
            assertFalse(it, file.refresh())
            assertEquals(SHIPPED, file.isha())
            assertEquals(SHIPPED, iqamaFile().isha())
        }
    }

    @Test
    fun anOlderFileNeverReplacesANewerOne() = runTest {
        val file = iqamaFile()
        answer = { json(isha = 35, updated = "2020-01-01") }

        assertTrue(file.refresh())

        assertEquals(SHIPPED, file.isha())
    }

    @Test
    fun anUpdatedAppReplacesAnOldDownload() = runTest {
        saved.writeText(json(isha = 35, updated = "2020-01-01"))

        assertEquals(SHIPPED, iqamaFile().isha())
    }

    @Test
    fun aDamagedSavedCopyFallsBackToTheShippedOne() = runTest {
        saved.writeText("{")

        assertEquals(SHIPPED, iqamaFile().isha())
    }

    private val saved get() = File(context.filesDir, "iqama.json")

    private fun iqamaFile() = IqamaFile(context) { answer() }

    private suspend fun IqamaFile.isha() =
        times.first().ruleFor("SA", LocalDate.parse("2026-12-26"))?.minutes?.get(Prayer.Isha)

    private fun json(isha: Int, updated: String = "2099-01-01") =
        """{"updated": "$updated", "countries": [{"country": "SA", "source": "https://example.com",
            "iqama": {"fajr": 25, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": $isha}}]}"""

    private companion object {
        const val SHIPPED = 20
    }
}
