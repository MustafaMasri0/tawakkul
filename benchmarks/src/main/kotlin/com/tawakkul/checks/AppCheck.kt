package com.tawakkul.checks

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import java.util.regex.Pattern
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.rules.TestName

abstract class AppCheck {
    @get:Rule
    val name = TestName()

    protected val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    protected fun installAfresh() {
        shell("settings put global hide_error_dialogs 1")
        device.findObjects(By.res("android:id/aerr_wait")).forEach { it.click() }
        shell("pm clear $PACKAGE")
        shell("pm grant $PACKAGE android.permission.POST_NOTIFICATIONS")
    }

    protected fun openTheApp() {
        shell("am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $PACKAGE/$ACTIVITY")
        find(By.descContains("Open contents"))
    }

    protected fun chooseRiyadh() {
        find(By.textContains("Set prayer times")).click()
        find(By.text("Choose city")).click()
        find(By.clazz("android.widget.EditText")).text = "riyad"
        find(By.text("Saudi Arabia")).click()
    }

    protected fun closeTheApp() {
        shell("cmd statusbar collapse")
        shell("am force-stop $PACKAGE")
        assertFalse(crashes(), crashes().contains(PACKAGE))
    }

    protected fun takeAPicture() {
        InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let {
            device.takeScreenshot(File(it, "${name.methodName}.png"))
        }
    }

    protected fun find(target: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(target), TIMEOUT_MILLIS)) {
            "Not on screen: $target. ${crashes()} ${failedDownloads()} Shown instead: ${shown()}"
        }

    protected fun tapOnceItSettles(target: BySelector) = onceItSettles(target) { it.click() }

    protected fun onceItSettles(target: BySelector, act: (UiObject2) -> Unit) {
        val acted = waitUntil {
            try {
                act(find(target))
                true
            } catch (_: StaleObjectException) {
                false
            }
        }
        check(acted) { "It kept moving: $target" }
    }

    protected fun waitUntil(condition: () -> Boolean) = device.wait({ condition() }, TIMEOUT_MILLIS) == true

    protected fun shell(command: String): String = device.executeShellCommand(command)

    private fun shown() = device.findObjects(By.pkg(Pattern.compile(".+")))
        .mapNotNull { runCatching { it.text ?: it.contentDescription }.getOrNull() }

    private fun failedDownloads() = shell("logcat -d -v raw -s AdhanDownloads:W").lineSequence()
        .filterNot { it.startsWith("-----") }
        .take(3)
        .joinToString(" ")

    private fun crashes() = shell("logcat -b events -d -s am_anr am_crash")

    protected companion object {
        const val PACKAGE = "com.tawakkul.tawakkul"
        const val ACTIVITY = "com.tawakkul.MainActivity"
        const val TIMEOUT_MILLIS = 60_000L
    }
}
