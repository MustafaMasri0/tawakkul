package com.tawakkul.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HizbQuarterTest {
    @Test
    fun placesAQuarterInItsHizbAndJuz() {
        val quarter = HizbQuarter(19, VerseKey(2, 203), 32)

        assertEquals(5, quarter.hizb)
        assertEquals(3, quarter.juz)
        assertEquals(2, quarter.quarter)
        assertFalse(quarter.startsJuz)
    }

    @Test
    fun knowsWhichQuartersOpenAJuz() {
        assertTrue(HizbQuarter(17, VerseKey(2, 253), 42).startsJuz)
        assertEquals(30, HizbQuarter(240, VerseKey(114, 1), 604).juz)
    }
}
