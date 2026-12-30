package com.tawakkul.checks

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdhkarVersesCheck : AppCheck() {
    private val adhkar = By.text("Adhkar")

    @Before
    fun openTheAdhkarPage() {
        installAfresh()
        openTheApp()
        tapOnceItSettles(By.desc("Open the Tawakkul page"))
        find(By.scrollable(true))
        if (!device.hasObject(adhkar)) {
            onceItSettles(By.scrollable(true)) { it.scrollUntil(Direction.DOWN, Until.findObject(adhkar)) }
        }
        tapOnceItSettles(adhkar)
        find(By.text("Daily"))
    }

    @After
    fun leaveTheDeviceAsItWas() {
        takeAPicture()
        closeTheApp()
    }

    @Test
    fun aVerseIsHeardUntilThePersonMovesOn() {
        tapOnceItSettles(By.text("Morning"))
        tapOnceItSettles(By.text("Next · 2 of 25"))
        tapOnceItSettles(By.desc("Play, Al-Ikhlas 112:1–4"))
        assertTrue("The verse never sounded", waitUntil(::isSounding))

        tapOnceItSettles(By.text("Next · 3 of 25"))

        assertTrue("The verse went on", waitUntil { !isSounding() })
    }

    @Test
    fun alMulkIsHeardAtTheEndOfTheSleepSet() {
        tapOnceItSettles(By.text("Before sleep"))
        tapOnceItSettles(By.text("No thanks"))
        tapOnceItSettles(By.desc("More options"))
        tapOnceItSettles(By.text("Mark as done"))

        tapOnceItSettles(By.desc("Play, Surah Al-Mulk"))

        assertTrue("Al-Mulk never sounded", waitUntil(::isSounding))
    }

    @Test
    fun aDhikrIsSharedThroughTheShareSheet() {
        tapOnceItSettles(By.text("Morning"))
        tapOnceItSettles(By.desc("More options"))
        tapOnceItSettles(By.text("Share"))

        assertTrue("No share sheet came", waitUntil { SHARE_SHEET in shell("dumpsys activity activities") })
        device.pressBack()
        find(By.text("Morning adhkar"))
    }

    private fun isSounding() = shell("dumpsys media_session").substringAfter(PACKAGE, "").contains("state=PLAYING")

    private companion object {
        const val SHARE_SHEET = "ChooserActivity"
    }
}
