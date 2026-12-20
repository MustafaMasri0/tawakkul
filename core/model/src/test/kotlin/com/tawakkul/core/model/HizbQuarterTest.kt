package com.tawakkul.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HizbQuarterTest {
    @Test
    fun placesAQuarterInItsHizbAndJuz() {
        val quarter = HizbQuarter(19)

        assertEquals(5, quarter.hizb)
        assertEquals(3, quarter.juz)
        assertEquals(2, quarter.quarterOfHizb)
        assertFalse(quarter.startsJuz)
    }

    @Test
    fun knowsWhichQuartersOpenAJuz() {
        assertTrue(HizbQuarter(17).startsJuz)
        assertEquals(30, HizbQuarter(240).juz)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsQuartersOutsideTheMushaf() {
        HizbQuarter(241)
    }
}
