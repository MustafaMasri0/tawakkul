package com.tawakkul.checks

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import java.util.regex.Pattern
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ListeningCheck {
    @get:Rule
    val name = TestName()

    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Before
    fun openAFreshApp() {
        hideDialogsOfOtherApps()
        shell("pm clear $PACKAGE")
        shell("pm grant $PACKAGE android.permission.POST_NOTIFICATIONS")
        openTheApp()
    }

    @After
    fun leaveTheDeviceAsItWas() {
        InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let {
            device.takeScreenshot(File(it, "${name.methodName}.png"))
        }
        shell("cmd connectivity airplane-mode disable")
        shell("am force-stop $PACKAGE")
        assertFalse(crashes(), crashes().contains(PACKAGE))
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

    private fun hideDialogsOfOtherApps() {
        shell("settings put global hide_error_dialogs 1")
        device.findObjects(By.res("android:id/aerr_wait")).forEach { it.click() }
    }

    private fun openTheApp() {
        shell("am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $PACKAGE/$ACTIVITY")
        find(By.descContains("Open contents"))
    }

    private fun reciting(verse: Int) = By.descContains("Al-Fatihah $verse. $OPEN_PLAYER")

    private fun find(target: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(target), TIMEOUT_MILLIS)) {
            "Not on screen: $target. ${crashes()} Shown instead: ${shown()}"
        }

    private fun shown() = device.findObjects(By.pkg(Pattern.compile(".+")))
        .mapNotNull { runCatching { it.text ?: it.contentDescription }.getOrNull() }

    private fun crashes() = shell("logcat -b events -d -s am_anr am_crash")

    private fun isPlaying() = shell("dumpsys media_session").substringAfter(PACKAGE, "").contains("state=PLAYING")

    private fun waitUntil(condition: () -> Boolean) = device.wait({ condition() }, TIMEOUT_MILLIS) == true

    private fun shell(command: String): String = device.executeShellCommand(command)

    private companion object {
        const val PACKAGE = "com.tawakkul.tawakkul"
        const val ACTIVITY = "com.tawakkul.MainActivity"
        const val OPEN_PLAYER = "Open the player"
        const val TIMEOUT_MILLIS = 60_000L
    }
}
