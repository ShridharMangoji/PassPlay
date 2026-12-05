package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.Player
import com.example.ui.components.PassPhoneOverlay
import com.example.ui.theme.PassPlayTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PassPhoneFlowRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `pass phone overlay displays player name and advances when tapped`() {
        val player = Player(1L, "Riya", "🦊", 0xFF8B5CF6L)

        composeTestRule.setContent {
            PassPlayTheme(reduceMotion = true) {
                var ready by remember { mutableStateOf(false) }
                if (!ready) {
                    PassPhoneOverlay(
                        player = player,
                        subtitle = "Round 1 · Get ready!",
                        onReady = { ready = true }
                    )
                } else {
                    Text("ACTIVE_TURN_READY")
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pass_phone_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("Riya").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pass_phone_continue_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("ACTIVE_TURN_READY").assertIsDisplayed()
    }
}
