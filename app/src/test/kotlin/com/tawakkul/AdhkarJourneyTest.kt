package com.tawakkul

import android.os.Looper
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-xhdpi")
class AdhkarJourneyTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun sayingASetLeadsToItsStar() {
        openAdhkar()
        capture("page")
        tap(row("After prayer"))
        awaitNode(counter)

        var taps = 0
        while (!isShown(hasText("You have finished this set"))) {
            assertTrue("The set never ended", taps++ < MOST_TAPS)
            if (isShown(counter)) compose.onNode(counter).performClick()
            shadowOf(Looper.getMainLooper()).idle()
        }
        capture("end")
        tap(hasText("Done"))

        awaitNode(row("After prayer") and hasStar)
    }

    @Test
    fun leavingHalfwayKeepsTheExactPlace() {
        openAdhkar()
        tap(row("Morning"))
        awaitNode(hasStateDescription("0 of 1"))
        capture("ayat_al_kursi")
        tap(counter)
        awaitNode(hasStateDescription("0 of 3"))
        repeat(2) { tap(counter) }
        awaitNode(hasStateDescription("2 of 3"))
        capture("ikhlas")
        goBack()
        awaitNode(row("Morning") and hasText("1 of 25", substring = true))
        goBack()

        openAdhkarFromTheHub()
        tap(row("Morning"))

        awaitNode(hasStateDescription("2 of 3"))
        assertTrue(isShown(hasText("2 of 25")))
    }

    @Test
    fun aSetReadOnOnePageIsDoneAndTheChoiceIsRemembered() {
        openAdhkar()
        tap(row("Before sleep"))
        awaitNode(hasText("Remind you at", substring = true))
        capture("sleep_offer")
        tap(hasText("No thanks"))
        awaitNode(counter)
        tap(hasContentDescription("More options"))
        tap(hasText("Read on one page"))
        awaitNode(hasText("3 times"))
        capture("one_page")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Done"))
        tap(hasText("Done"))
        awaitNode(row("Before sleep") and hasStar)

        tap(row("Evening"))
        awaitNode(hasText("Once"))
        assertTrue(!isShown(counter))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-hdpi")
    fun onATabletASetOpensBesideTheReader() {
        openAdhkar()
        tap(row("Morning"))
        awaitNode(counter)
        capture("tablet_landscape")

        assertTrue(isShown(contents))
    }

    @Test
    @Config(qualifiers = "ar-ldrtl-w800dp-h1280dp-port-night-hdpi")
    fun onATabletInPortraitASetOpensInTheSheet() {
        tap(hasContentDescription("افتح صفحة توكّل"))
        awaitNode(hasText("الأذكار"))
        compose.onNode(hasText("الأذكار")).performScrollTo()
        tap(hasText("الأذكار"))
        tap(row("المساء"))
        awaitNode(hasClickAction() and hasStateDescription("٠ من ١"))
        capture("tablet_portrait_ar_night")
    }

    private fun openAdhkar() {
        tap(hasContentDescription("Open the Tawakkul page"))
        openAdhkarFromTheHub()
    }

    private fun openAdhkarFromTheHub() {
        awaitNode(hasText("Explore"))
        compose.onNode(hasText("Adhkar")).performScrollTo()
        tap(hasText("Adhkar"))
        awaitNode(hasText("Daily"))
    }

    private fun row(title: String) = hasClickAction() and hasText(title)

    private fun goBack() {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun tap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performClick()
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            isShown(matcher)
        }
        compose.waitForIdle()
    }

    private fun isShown(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private fun capture(name: String) = captureScreenRoboImage("build/outputs/roborazzi/adhkar_$name.png")

    private companion object {
        const val TIMEOUT = 30_000L
        const val MOST_TAPS = 400

        val hasStar = hasContentDescription("Done")
        val contents = hasContentDescription("Al-Fatihah, page", substring = true)
        val counter = SemanticsMatcher("is the counter") {
            it.config.getOrNull(SemanticsProperties.StateDescription)?.contains(Regex("^\\d+ of \\d+$|^Complete$")) ==
                true
        }
    }
}
