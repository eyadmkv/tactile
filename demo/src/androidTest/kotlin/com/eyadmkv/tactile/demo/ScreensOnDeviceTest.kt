package com.eyadmkv.tactile.demo

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Walks the real app on a device: every screen composes, in both themes, with the navigation and
 * the theme switch doing what they say.
 */
@RunWith(AndroidJUnit4::class)
class ScreensOnDeviceTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val screens = listOf(
        "screen-motion",
        "screen-haptics",
        "screen-interactions",
        "screen-combos",
        "screen-about",
    )

    @Test
    fun everyScreenRendersInBothThemes() {
        screens.forEachIndexed { index, tag ->
            rule.onNodeWithTag("nav-$index").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag(tag).assertExists()
        }
        rule.onNodeWithTag("theme").performClick()
        rule.waitForIdle()
        screens.forEachIndexed { index, tag ->
            rule.onNodeWithTag("nav-$index").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag(tag).assertExists()
        }
    }
}
