package com.tawakkul

import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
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
    fun aDhikrIsFoundSavedAndOpenedFromFavorites() {
        openAdhkar()
        tap(hasContentDescription("Search adhkar"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("سبحان الذي سخر لنا هذا")
        awaitNode(hasText("Adhkar"))
        capture("search")
        tap(row("travel"))
        awaitNode(counter)
        tap(hasContentDescription("Favorite"))
        awaitNode(hasContentDescription("Favorite") and isOn())
        capture("found")
        goBack()
        awaitNode(hasSetTextAction())
        goBack()

        openRow("Favorites", "1 saved")
        awaitNode(row("travel"))
        capture("favorites")
        tap(row("travel"))
        awaitNode(counter)
        tap(hasContentDescription("Favorite"))
        awaitNode(hasContentDescription("Favorite") and isOff())
        goBack()
        awaitNode(hasText("Nothing saved yet"))
    }

    @Test
    fun aQuotedPartOfAVerseSaysItsMeaningIsTheWholeVerse() {
        openAdhkar()
        tap(hasContentDescription("Search adhkar"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("prostrated to the One Who created")
        tap(row("My face has prostrated to the One Who created it and brought"))
        awaitNode(counter)
        tap(hasContentDescription("Favorite"))
        awaitNode(hasContentDescription("Favorite") and isOn())
        awaitNode(hasText("23:14 in full: ", substring = true))
        capture("part_of_a_verse")
        goBack()
        goBack()

        openRow("Favorites", "1 saved")
        awaitNode(row("My face has prostrated"))
    }

    @Test
    fun theThreeQulsAreNamedInFavorites() {
        openAdhkar()
        tap(row("Before sleep"))
        tap(hasText("No thanks"))
        awaitNode(counter)
        tap(hasContentDescription("Favorite"))
        awaitNode(hasContentDescription("Favorite") and isOn())
        goBack()
        openRow("Favorites", "1 saved")

        awaitNode(row("Al-Ikhlas"))
    }

    @Test
    fun aDhikrThatCannotBeSavedKeepsItsText() {
        openAdhkar()
        openRow("My dhikr")
        awaitNode(hasText("No dhikr of your own yet"))
        SQLiteDatabase.openDatabase(compose.activity.getDatabasePath("user.db").path, null, 0).use {
            it.execSQL("CREATE TRIGGER full BEFORE INSERT ON own_dhikr BEGIN SELECT RAISE(FAIL, 'full'); END")
        }
        tap(hasContentDescription("Add dhikr"))
        awaitNode(hasSetTextAction() and hasText("Dhikr"))
        compose.onNode(hasSetTextAction() and hasText("Dhikr")).performTextInput("A long dhikr")
        tap(hasText("Save"))

        awaitNode(hasText("Couldn’t save. Your text is still here."))
        assertTrue(isShown(hasSetTextAction() and hasText("A long dhikr")))
    }

    @Test
    fun theBookOpensByOccasion() {
        openAdhkar()
        openRow("All occasions")
        awaitNode(row("waking"))
        capture("occasions")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("132"))
        tap(row("132"))

        awaitNode(hasContentDescription("Share"))
        capture("last_chapter")
        assertTrue(!isShown(counter))
    }

    @Test
    fun anOwnDhikrIsAddedCountedResetAndDeleted() {
        openAdhkar()
        openRow("My dhikr")
        tap(hasContentDescription("Add dhikr"))
        awaitNode(hasSetTextAction() and hasText("Dhikr"))
        compose.onNode(hasSetTextAction() and hasText("Dhikr")).performTextInput("سبحان الله وبحمده")
        compose.onNode(hasSetTextAction() and hasText("Target (optional)")).performTextInput("5")
        tap(hasText("Save"))
        tap(row("سبحان الله وبحمده") and hasText("5 times"))
        awaitNode(hasStateDescription("0 of 5"))
        repeat(3) { tap(counter) }
        awaitNode(hasStateDescription("3 of 5"))
        goBack()
        tap(row("سبحان الله وبحمده") and hasText("3 of 5"))
        awaitNode(hasStateDescription("3 of 5"))
        tap(hasText("Reset"))
        awaitNode(hasStateDescription("0 of 5"))
        tap(hasText("Undo"))
        awaitNode(hasStateDescription("3 of 5"))
        capture("own")

        tap(hasContentDescription("More options"))
        tap(hasText("Delete"))
        awaitNode(hasText("Delete this dhikr?"))
        tap(hasText("Delete"))
        awaitNode(hasText("No dhikr of your own yet"))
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

    private fun openRow(title: String, detail: String = "") {
        val target = row(title) and hasText(detail, substring = true)
        awaitNode(target)
        compose.onNode(target).performScrollTo()
        tap(target)
    }

    private fun row(title: String) = hasClickAction() and hasText(title, substring = true)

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
