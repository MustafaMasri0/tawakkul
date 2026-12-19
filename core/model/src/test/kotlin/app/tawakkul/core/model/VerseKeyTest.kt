package app.tawakkul.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class VerseKeyTest {
    @Test
    fun parsesAndPrintsSurahColonAyah() {
        val key = VerseKey.parse("2:255")
        assertEquals(VerseKey(2, 255), key)
        assertEquals("2:255", key.toString())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsSurahOutsideTheQuran() {
        VerseKey(115, 1)
    }
}
