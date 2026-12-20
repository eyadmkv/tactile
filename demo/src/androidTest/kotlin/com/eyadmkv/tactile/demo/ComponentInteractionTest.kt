package com.eyadmkv.tactile.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eyadmkv.tactile.rememberTactileSwipeState
import com.eyadmkv.tactile.tactileClickable
import com.eyadmkv.tactile.tactileSwipeToDismiss
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The components under a real touch dispatch, which is the only place a gesture is real. */
@RunWith(AndroidJUnit4::class)
class ComponentInteractionTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun tactileClickableRunsTheClickOnce() {
        var clicks = 0
        rule.setContent {
            Box(
                Modifier
                    .size(120.dp)
                    .background(Color.Gray)
                    .testTag("target")
                    .tactileClickable(onClick = { clicks++ }),
            )
        }
        rule.onNodeWithTag("target").performClick()
        rule.waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun aSwipePastTheThresholdDismissesTheRow() {
        var dismissed = false
        rule.setContent {
            Box(
                Modifier
                    .size(width = 320.dp, height = 64.dp)
                    .background(Color.Gray)
                    .testTag("row")
                    .tactileSwipeToDismiss(
                        state = rememberTactileSwipeState(),
                        onDismiss = { dismissed = true },
                        threshold = 0.4f,
                    ),
            )
        }
        rule.onNodeWithTag("row").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertTrue("a swipe across the whole row did not dismiss it", dismissed)
    }

    @Test
    fun aSmallSwipeDoesNotDismiss() {
        var dismissed = false
        rule.setContent {
            Box(
                Modifier
                    .size(width = 320.dp, height = 64.dp)
                    .background(Color.Gray)
                    .testTag("row")
                    .tactileSwipeToDismiss(
                        state = rememberTactileSwipeState(),
                        onDismiss = { dismissed = true },
                        threshold = 0.4f,
                    ),
            )
        }
        rule.onNodeWithTag("row").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 40f) }
        rule.waitForIdle()
        assertEquals(false, dismissed)
    }
}
