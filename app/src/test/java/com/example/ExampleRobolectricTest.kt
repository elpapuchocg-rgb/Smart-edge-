package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SmartEdge", appName)
  }

  @Test
  fun `open smart panel and launch floating calculator`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val viewModel = com.example.ui.SmartEdgeViewModel(app)
    composeTestRule.setContent {
      com.example.ui.theme.SmartEdgeTheme {
        SmartEdgeAppRoot(viewModel = viewModel, onApplyWindowBrightness = {})
      }
    }

    composeTestRule.onNodeWithTag("open_panel_button").performClick()
    composeTestRule.onNodeWithTag("smart_panel_drawer").assertIsDisplayed()

    composeTestRule.onNodeWithTag("panel_tool_calculator").performClick()
    composeTestRule.onNodeWithTag("floating_mini_window").assertIsDisplayed()

    composeTestRule.onNodeWithTag("calc_key_7").performClick()
    composeTestRule.onNodeWithTag("calc_key_+").performClick()
    composeTestRule.onNodeWithTag("calc_key_5").performClick()
    composeTestRule.onNodeWithTag("calc_key_=").performClick()

    composeTestRule.onNodeWithText("12").assertIsDisplayed()
  }
}
