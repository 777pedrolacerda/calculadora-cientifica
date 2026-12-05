package dev.scientificcalculator.app

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun launcherDisplaysTheAppName() {
        val title = compose.activity.getString(R.string.app_name)
        compose.onNodeWithText(title).assertIsDisplayed()
    }

    @Test
    fun calculaSenoEmGraus() {
        compose.onNodeWithTag("expressao").performTextInput("sin(30)")
        compose.onNodeWithText("=").performScrollTo().performClick()
        compose.waitUntil(10000) {
            compose.onAllNodes(androidx.compose.ui.test.hasTestTag("resultado") and
                androidx.compose.ui.test.hasText("0.5")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("resultado").assertTextEquals("0.5")
    }
}
