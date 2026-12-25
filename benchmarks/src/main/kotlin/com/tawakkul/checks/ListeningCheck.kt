package com.tawakkul.checks

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ListeningCheck : AppCheck() {
    @Before
    fun openAFreshApp() {
        installAfresh()
        openTheApp()
    }

    @After
    fun leaveTheDeviceAsItWas() {
        takeAPicture()
        shell("cmd connectivity airplane-mode disable")
        closeTheApp()
    }

    @Test
    fun recitationGoesOnInTheBackgroundAndObeysTheNotification() {
        find(By.desc("Play")).click()
        find(reciting(verse = 2))

        device.pressHome()
        assertTrue("Stopped in the background", isPlaying())

        device.openNotification()
        find(By.desc("Pause")).click()
        assertTrue("The notification did not pause", waitUntil { !isPlaying() })
        find(By.desc("Play")).click()
        assertTrue("The notification did not resume", waitUntil { isPlaying() })
        device.pressHome()

        openTheApp()
        find(By.descContains(OPEN_PLAYER))
        assertFalse("Stopped following", device.hasObject(By.text("Back to the recitation")))
    }

    @Test
    fun aDownloadedSurahPlaysWithoutInternet() {
        find(By.desc("Play")).click()
        find(By.descContains(OPEN_PLAYER)).click()
        find(By.textStartsWith("Download ·")).click()
        find(By.text("Downloaded"))
        shell("am force-stop $PACKAGE")
        shell("cmd connectivity airplane-mode enable")

        openTheApp()
        find(By.desc("Play")).click()

        find(reciting(verse = 3))
    }

    private fun reciting(verse: Int) = By.descContains("Al-Fatihah $verse. $OPEN_PLAYER")

    private fun isPlaying() = shell("dumpsys media_session").substringAfter(PACKAGE, "").contains("state=PLAYING")

    private companion object {
        const val OPEN_PLAYER = "Open the player"
    }
}
