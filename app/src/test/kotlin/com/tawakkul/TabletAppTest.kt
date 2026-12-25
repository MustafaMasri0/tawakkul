package com.tawakkul

import android.app.Application
import android.content.ComponentName
import android.os.Binder
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.tawakkul.core.audio.RecitationService
import org.junit.Assert.assertFalse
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

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-hdpi")
    fun contentsAndSearchEnglish() = goesThroughPlacesBesideThePanel("landscape_en", English)

    @Test
    @Config(qualifiers = "ar-ldrtl-w1280dp-h800dp-land-night-hdpi")
    fun contentsAndSearchArabicNight() = goesThroughPlacesBesideThePanel("landscape_ar_night", Arabic)

    @Test
    @Config(qualifiers = "w1024dp-h768dp-land-hdpi")
    fun contentsAndSearchNarrow() = goesThroughPlacesBesideThePanel("narrow_en", English)

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-hdpi")
    fun aResultInTheSheetShowsThePageAndBackReturnsToTheResults() {
        awaitNode(hasContentDescription(English.search))
        compose.onNode(hasContentDescription(English.contents, substring = true)).performClick()
        awaitNode(hasContentDescription(English.searchField))
        capture("portrait_en_contents")
        compose.onNode(hasContentDescription(English.searchField)).performClick()
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("2:255")
        awaitNode(hasText(AYAT_AL_KURSI, substring = true))
        capture("portrait_en_search")

        compose.onNode(hasText(AYAT_AL_KURSI, substring = true)).performClick()
        awaitNode(hasContentDescription("Al-Baqarah, page", substring = true))
        compose.waitUntil(TIMEOUT) { !isShown(hasSetTextAction()) }

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        awaitNode(hasText(AYAT_AL_KURSI, substring = true))
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    fun backFromASurahOpenedInTheSheetReturnsToTheReadingPosition() = returnsToTheReadingPositionFromContents()

    @Test
    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    fun backFromASurahOpenedOnAPhoneReturnsToTheReadingPosition() = returnsToTheReadingPositionFromContents()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun askingForSearchAgainKeepsTheQueryAndReturnsToTheField() {
        awaitNode(hasContentDescription(English.search))
        compose.onNode(hasContentDescription(English.search)).performClick()
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("2:255")
        awaitNode(hasText(AYAT_AL_KURSI, substring = true))
        compose.onNode(hasText(AYAT_AL_KURSI, substring = true)).performClick()
        awaitNode(hasContentDescription("Al-Baqarah, page", substring = true))
        compose.onNode(hasSetTextAction()).assertIsNotFocused()

        compose.onNode(hasContentDescription(English.search) and hasSetTextAction().not()).performClick()

        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused().assert(hasText("2:255"))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun closingSearchGivesTheKeysBackToTheReader() {
        openSearch()
        compose.onNode(hasContentDescription(English.close)).performClick()
        compose.waitUntil(TIMEOUT) { !isShown(hasSetTextAction()) }

        compose.onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.F) } }

        awaitNode(hasSetTextAction())
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun closingVerseActionsLeavesTheKeyboardClosed() {
        openSearch()
        compose.onNode(hasSetTextAction()).assertIsFocused().performTextInput("light")

        compose.onAllNodes(hasContentDescription(English.verse, substring = true)).onFirst().performTouchInput {
            longClick(center)
        }
        awaitNode(hasText(English.copy))
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        awaitNode(hasSetTextAction())

        compose.onNode(hasSetTextAction()).assertIsNotFocused().assert(hasText("light"))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun backToReadingClosesThePanelFromAnyDepth() {
        openHub()
        compose.onNode(hasContentDescription(English.contents, substring = true)).performClick()
        awaitNode(hasText("Saved"))
        compose.onNode(hasText("Saved")).performClick()
        awaitNode(hasText("Back to reading"))

        compose.onNode(hasText("Back to reading")).performClick()

        compose.waitUntil(TIMEOUT) { !isShown(hasContentDescription(English.close)) }
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun aSurahStartingMidPageIsTheOneBeingRead() {
        openSearch()
        compose.onNode(hasSetTextAction()).performTextInput("kahf")
        val result = hasText("Surah Al-Kahf") and hasClickAction()
        awaitNode(result)
        compose.onNode(result).performClick()

        awaitNode(hasContentDescription("Al-Kahf, pages 293–294", substring = true))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-hdpi")
    fun playerEnglish() = playsBesideTheReader("landscape_en", English)

    @Test
    @Config(qualifiers = "ar-ldrtl-w1280dp-h800dp-land-night-hdpi")
    fun playerArabicNight() = playsBesideTheReader("landscape_ar_night", Arabic)

    @Test
    @Config(qualifiers = "w1024dp-h768dp-land-hdpi")
    fun playerNarrow() = playsBesideTheReader("narrow_en", English)

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-hdpi")
    fun playerPortraitEnglish() = playsBesideTheReader("portrait_en", English)

    @Test
    @Config(qualifiers = "ar-ldrtl-w800dp-h1280dp-port-hdpi")
    fun playerPortraitArabic() = playsBesideTheReader("portrait_ar", Arabic)

    @Test
    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    fun playStaysOnThePageOnAPhone() {
        awaitNode(hasContentDescription(English.play))
        playOnMobileData(English)

        awaitNode(hasContentDescription(English.openPlayer, substring = true))
        assertFalse(isShown(hasText(English.changeReciter)))
    }

    private fun playOnMobileData(words: Words) {
        holdTheRecitationAtItsStart()
        compose.onNode(hasContentDescription(words.play)).performClick()
        awaitNode(hasText(words.listen))
        assertFalse(isShown(hasText(words.changeReciter)))
        compose.onNode(hasText(words.listen)).performClick()
    }

    private fun holdTheRecitationAtItsStart() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val service = ComponentName(app, RecitationService::class.java)
        shadowOf(app).setComponentNameAndServiceForBindService(service, Binder())
    }

    private fun playsBesideTheReader(name: String, words: Words) {
        val reader = hasContentDescription(words.contents, substring = true)
        val close = hasContentDescription(words.close)
        awaitNode(reader)
        playOnMobileData(words)
        awaitNode(hasText(words.changeReciter))
        assertTrue(isShown(reader))
        assertFalse(isShown(hasContentDescription(words.back)))
        capture("${name}_player")

        compose.onNode(hasText(words.speed, substring = true)).performClick()
        awaitNode(hasContentDescription(words.back))
        capture("${name}_player_options")
        compose.onNode(hasContentDescription(words.back)).performClick()

        awaitNode(hasText(words.changeReciter))
        compose.onNode(hasText(words.changeReciter)).performClick()
        awaitNode(hasContentDescription(words.back))
        capture("${name}_reciters")
        compose.onNode(hasContentDescription(words.back)).performClick()
        awaitNode(hasText(words.changeReciter))

        compose.onNode(close).performClick()
        compose.waitUntil(TIMEOUT) { !isShown(close) }
        compose.onNode(hasContentDescription(words.openPlayer, substring = true)).performClick()
        awaitNode(hasText(words.changeReciter))
    }

    private fun returnsToTheReadingPositionFromContents() {
        val baqarah = (hasText(English.baqarah) or hasContentDescription(English.baqarah)) and hasClickAction()
        awaitNode(hasContentDescription(English.contents, substring = true))
        compose.onNode(hasContentDescription(English.contents, substring = true)).performClick()
        awaitNode(baqarah)
        compose.onNode(baqarah).performClick()
        awaitNode(hasText(English.backToStart))

        compose.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
            assertFalse(it.isFinishing)
        }

        compose.waitUntil(TIMEOUT) { !isShown(hasText(English.backToStart)) }
        awaitNode(hasContentDescription("Al-Fatihah, page 1", substring = true))
    }

    private fun openSearch() {
        awaitNode(hasContentDescription(English.search))
        compose.onNode(hasContentDescription(English.search)).performClick()
        awaitNode(hasSetTextAction())
    }

    private fun goesThroughPlacesBesideThePanel(name: String, words: Words) {
        val contents = hasContentDescription(words.contents, substring = true)
        val back = hasContentDescription(words.back)
        val close = hasContentDescription(words.close)
        val baqarah = (hasText(words.baqarah) or hasContentDescription(words.baqarah)) and hasClickAction()
        awaitNode(contents)
        compose.onNode(contents).performClick()
        awaitNode(baqarah)
        assertFalse(isShown(back))
        capture("${name}_contents")

        compose.onNode(baqarah).performClick()
        awaitNode(contents and hasContentDescription(words.baqarah, substring = true))
        awaitNode(baqarah and hasText(words.readingNow, substring = true))
        assertTrue(isShown(close))
        capture("${name}_contents_moved")

        compose.onNode(hasContentDescription(words.searchField)).performClick()
        awaitNode(hasSetTextAction())
        assertTrue(isShown(back))
        listOf("2:255" to words.baqarah, "18:10" to words.kahf).forEach { (query, surah) ->
            compose.onNode(hasSetTextAction()).performTextReplacement(query)
            val result = hasText(words.goTo(surah, query), substring = true) and hasClickAction()
            awaitNode(result)
            compose.onNode(result).performClick()
            awaitNode(contents and hasContentDescription(surah, substring = true))
            assertTrue(isShown(result) && isShown(close))
        }
        compose.onNode(hasSetTextAction()).performTextReplacement(words.phrase)
        awaitNode(hasText(words.arabicText, substring = true))
        capture("${name}_search")

        compose.onNode(close).performClick()
        compose.waitUntil(TIMEOUT) { !isShown(close) }
        assertTrue(isShown(contents and hasContentDescription(words.kahf, substring = true)))
        assertTrue(isShown(hasText(words.backToStart)))
    }

    private fun openHub() {
        awaitNode(hasContentDescription(English.openHub))
        compose.onNode(hasContentDescription(English.openHub)).performClick()
        awaitNode(hasContentDescription(English.settings))
    }

    private fun opensFeaturesBesideTheReader(name: String, words: Words) {
        val reader = hasContentDescription(words.contents, substring = true)
        awaitNode(reader)
        capture(name)

        compose.onNode(hasContentDescription(words.openHub)).performClick()
        awaitNode(hasText(words.continueReading))
        assertTrue(isShown(reader))
        capture("${name}_hub")

        compose.onNode(hasContentDescription(words.settings)).performClick()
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
        val continueReading: String,
        val back: String,
        val close: String,
        val copy: String,
        val verse: String,
        val search: String,
        val searchField: String,
        val baqarah: String,
        val kahf: String,
        val readingNow: String,
        val arabicText: String,
        val phrase: String,
        val backToStart: String,
        val play: String,
        val openPlayer: String,
        val changeReciter: String,
        val listen: String,
        val speed: String,
        private val digits: String,
    ) {
        fun goTo(surah: String, query: String) = "$surah " +
            query.substringAfter(':').map { digits[it.digitToInt()] }.joinToString("")
    }

    private companion object {
        const val TIMEOUT = 60_000L
        const val AYAT_AL_KURSI = "Al-Baqarah 255"
        const val OPENING = 150L
        const val SWIPE_STEPS = 6
        const val SWIPE_STEP = 70f

        val English = Words(
            contents = "Open contents",
            openHub = "Open the Tawakkul page",
            settings = "Settings",
            continueReading = "Continue reading",
            back = "Back",
            close = "Close the panel",
            copy = "Copy",
            verse = ", verse 5",
            search = "Search",
            searchField = "Search the Quran or go to a surah, page or verse",
            baqarah = "Al-Baqarah",
            kahf = "Al-Kahf",
            readingNow = "Reading now",
            arabicText = "Arabic text",
            phrase = "الكهف",
            backToStart = "Back to page 1",
            play = "Play",
            openPlayer = "Open the player",
            changeReciter = "Change reciter",
            listen = "Listen",
            speed = "1×",
            digits = "0123456789",
        )
        val Arabic = Words(
            contents = "افتح الفهرس",
            openHub = "افتح صفحة توكّل",
            settings = "الإعدادات",
            continueReading = "متابعة القراءة",
            back = "رجوع",
            close = "إغلاق اللوحة",
            copy = "نسخ",
            verse = "الآية ٥",
            search = "بحث",
            searchField = "ابحث في القرآن أو انتقل إلى سورة أو صفحة أو آية",
            baqarah = "البقرة",
            kahf = "الكهف",
            readingNow = "تقرؤها الآن",
            arabicText = "نص القرآن",
            phrase = "الكهف",
            backToStart = "العودة إلى الصفحة ١",
            play = "تشغيل",
            openPlayer = "افتح المشغّل",
            changeReciter = "تغيير القارئ",
            listen = "الاستماع",
            speed = "١×",
            digits = "٠١٢٣٤٥٦٧٨٩",
        )
    }
}
