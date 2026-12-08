package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `app name is Orbit`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Orbit", appName)
  }

  @Test
  fun `main menu navigates to gameplay and supports pause and home`() {
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("orbit_logo_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("menu_best_score").assertIsDisplayed()
    composeTestRule.onNodeWithTag("play_button").assertIsDisplayed().performClick()

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("current_score_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbit_game_canvas").assertIsDisplayed()

    composeTestRule.onNodeWithTag("pause_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("PAUSED").assertIsDisplayed()

    composeTestRule.onNodeWithTag("pause_home_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("play_button").assertIsDisplayed()
  }
}
