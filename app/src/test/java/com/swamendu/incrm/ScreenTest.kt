package com.swamendu.incrm

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.core.app.ApplicationProvider
import com.swamendu.incrm.ui.CallingPane
import com.swamendu.incrm.ui.CrmState
import com.swamendu.incrm.ui.IncCrmTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The first test that composes a real screen. The card screen broke four times
 * this year while every other check stayed green, because nothing ever rendered
 * a screen - only bitmaps.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun state(): CrmState {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        return CrmState(ctx, CoroutineScope(Dispatchers.Main))
    }

    @Test
    fun theCallingScreenRendersItsTargets() {
        val s = state()
        compose.setContent {
            IncCrmTheme(dark = false) {
                CallingPane(s) { }
            }
        }
        compose.onNodeWithText("Calling").assertIsDisplayed()
        // "Today" appears more than once on this screen, so ask for the unique labels
        compose.onNodeWithText("Daily target").assertIsDisplayed()
        compose.onNodeWithText("Monthly target").assertIsDisplayed()
        compose.onNodeWithText("Send a test notification now").assertIsDisplayed()
    }

    @Test
    fun aScreenInsideAScrollContainerStillRenders() {
        // the exact shape that broke twice: content inside weight + verticalScroll
        compose.setContent {
            IncCrmTheme(dark = false) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    androidx.compose.material3.Text("first row")
                    androidx.compose.material3.Text("second row")
                }
            }
        }
        compose.onNodeWithText("first row").assertIsDisplayed()
        compose.onNodeWithText("second row").assertIsDisplayed()
    }

    @Test
    fun theThemeBuildsWithoutThrowing() {
        // a smoke test: if the palette or typography is broken, this throws
        compose.setContent { IncCrmTheme(dark = true) { androidx.compose.material3.Text("ok") } }
        compose.onNodeWithText("ok").assertIsDisplayed()
        assertTrue(true)
    }
}
