package com.tawakkul

import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.tawakkul.core.audio.RecitationService
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-mdpi")
class RecitationNotificationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun tappingTheNotificationReturnsToTheReaderAndFollows() {
        val openHub = hasContentDescription("Open the Tawakkul page")
        awaitNode(openHub)
        compose.onNode(openHub).performClick()
        awaitNode(hasContentDescription("Settings"))

        compose.activityRule.scenario.onActivity {
            it.follow.stop()
            val tap = Intent().putExtra(RecitationService.EXTRA_OPEN_RECITATION, true)
            InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, tap)
        }

        awaitNode(openHub)
        compose.activityRule.scenario.onActivity { assertTrue(it.follow.following.value) }
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT = 60_000L
    }
}
