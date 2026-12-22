package com.tawakkul

import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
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
@Config(sdk = [35])
class TabletAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-hdpi")
    fun landscapeEnglish() = opensFeaturesBesideTheReader("landscape_en", English)

    @Test
    @Config(qualifiers = "ar-ldrtl-w1280dp-h800dp-land-night-hdpi")
    fun landscapeArabicNight() = opensFeaturesBesideTheReader("landscape_ar_night", Arabic)

    @Test
    @Config(qualifiers = "w1024dp-h768dp-land-hdpi")
    fun narrowLandscapeEnglish() = opensFeaturesBesideTheReader("narrow_en", English)

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-hdpi")
    fun portraitEnglish() = opensFeaturesBesideTheReader("portrait_en", English)

    @Test
    @Config(qualifiers = "ar-ldrtl-w800dp-h1280dp-port-hdpi")
    fun portraitArabic() = opensFeaturesBesideTheReader("portrait_ar", Arabic)

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    fun theSheetHandleOnlyOffersToClose() {
        openHub()

        val handle = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
        handle.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Collapse))
        handle.performSemanticsAction(SemanticsActions.Dismiss)

        awaitNode(hasContentDescription(English.openHub))
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    fun swipingTheSheetAwayWhileItOpensClosesThePage() {
        awaitNode(hasContentDescription(English.openHub))
        compose.mainClock.autoAdvance = false
        compose.onNode(hasContentDescription(English.openHub)).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        compose.mainClock.advanceTimeBy(OPENING)
        val handle = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
        val top = handle.fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { down(top) }
        repeat(SWIPE_STEPS) {
            compose.onRoot().performTouchInput { moveBy(Offset(0f, SWIPE_STEP)) }
            compose.mainClock.advanceTimeByFrame()
        }
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.autoAdvance = true

        awaitNode(hasContentDescription(English.openHub))
    }

    private fun openHub() {
        awaitNode(hasContentDescription(English.openHub))
        compose.onNode(hasContentDescription(English.openHub)).performClick()
        awaitNode(hasText(English.settings))
    }

    private fun opensFeaturesBesideTheReader(name: String, words: Words) {
        val reader = hasContentDescription(words.contents, substring = true)
        awaitNode(reader)
        capture(name)

        compose.onNode(hasContentDescription(words.openHub)).performClick()
        awaitNode(hasText(words.settings))
        assertTrue(isShown(reader))
        capture("${name}_hub")

        compose.onNode(hasText(words.settings)).performClick()
        awaitNode(hasContentDescription(words.back))
        assertTrue(isShown(reader))
        capture("${name}_settings")

        compose.onNode(hasContentDescription(words.close)).performClick()
        compose.waitUntil(TIMEOUT) { !isShown(hasContentDescription(words.close)) }

        compose.onAllNodes(hasContentDescription(words.verse, substring = true)).onFirst().performTouchInput {
            longClick(center)
        }
        awaitNode(hasText(words.copy))
        capture("${name}_verse")
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            isShown(matcher)
        }
        compose.waitForIdle()
    }

    private fun isShown(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private fun capture(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/tablet_$name.png")
    }

    private data class Words(
        val contents: String,
        val openHub: String,
        val settings: String,
        val back: String,
        val close: String,
        val copy: String,
        val verse: String,
    )

    private companion object {
        const val TIMEOUT = 60_000L
        const val OPENING = 150L
        const val SWIPE_STEPS = 6
        const val SWIPE_STEP = 70f

        val English = Words(
            contents = "Open contents",
            openHub = "Open the Tawakkul page",
            settings = "Settings",
            back = "Back",
            close = "Close the panel",
            copy = "Copy",
            verse = ", verse 5",
        )
        val Arabic = Words(
            contents = "افتح الفهرس",
            openHub = "افتح صفحة توكّل",
            settings = "الإعدادات",
            back = "رجوع",
            close = "إغلاق اللوحة",
            copy = "نسخ",
            verse = "الآية ٥",
        )
    }
}
