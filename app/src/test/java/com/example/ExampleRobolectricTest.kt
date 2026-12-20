package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.model.LauncherRoute
import com.example.ui.LauncherViewModel
import androidx.lifecycle.ViewModelProvider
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
  fun `home drawer and settings render without crashing`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_screen_canvas").assertExists()

    composeTestRule.activityRule.scenario.onActivity { activity ->
      val vm = ViewModelProvider(activity)[LauncherViewModel::class.java]
      vm.openDrawer()
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("app_drawer_screen").assertExists()

    composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_appearance_row").assertExists()
    composeTestRule.onNodeWithTag("settings_appearance_row").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_chip_system").assertExists()
    composeTestRule.onNodeWithTag("settings_back_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.activityRule.scenario.onActivity { activity ->
      val vm = ViewModelProvider(activity)[LauncherViewModel::class.java]
      vm.openSettings(LauncherRoute.GestureSettings)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gestures_reset_button").assertExists()
  }
}
