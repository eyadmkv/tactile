package com.eyadmkv.tactile

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eyadmkv.tactile.motion.LocalTactileMotion
import com.eyadmkv.tactile.motion.TactileMotion
import com.eyadmkv.tactile.motion.animatedSpec
import org.junit.Assert.assertEquals
import com.eyadmkv.tactile.haptics.TactileHaptics
import com.eyadmkv.tactile.haptics.rememberCurrentTactileHaptics
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class InteractionTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun aPressDoesNotRecomposeTheContent() {
        var compositions = 0
        rule.setContent {
            val source = remember { MutableInteractionSource() }
            Box(Modifier.size(120.dp).pressScale(source)) {
                compositions++
                Box(Modifier.fillMaxSize())
            }
        }
        rule.waitForIdle()
        val before = compositions

        rule.onRoot().performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(400)
        rule.waitForIdle()

        assertEquals(before, compositions)
    }

    @Test
    fun tactileClickableKeepsSemanticsAndFiresOnce() {
        var clicks = 0
        rule.setContent {
            Box(
                Modifier
                    .size(120.dp)
                    .testTag("target")
                    .tactileClickable(
                        onClick = { clicks++ },
                        onClickLabel = "Open settings",
                        role = Role.Button,
                    ),
            )
        }

        val node = rule.onNodeWithTag("target")
        node.assertHasClickAction()
        node.assertIsEnabled()
        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        node.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun tactileClickableReportsDisabledStateAndIgnoresClicks() {
        var clicks = 0
        rule.setContent {
            Box(
                Modifier
                    .size(120.dp)
                    .testTag("target")
                    .tactileClickable(onClick = { clicks++ }, enabled = false),
            )
        }

        rule.onNodeWithTag("target").assertIsNotEnabled()
        rule.onNodeWithTag("target").performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun swipeToDismissExposesAnAccessibilityAction() {
        var dismissed = 0
        rule.setContent {
            Box(
                Modifier
                    .size(200.dp)
                    .testTag("row")
                    .tactileSwipeToDismiss(state = rememberTactileSwipeState(), onDismiss = { dismissed++ }),
            )
        }

        rule.onNodeWithTag("row").performCustomAccessibilityActionWithLabel("Dismiss")
        rule.waitForIdle()

        assertEquals(1, dismissed)
    }

    @Test
    fun reduceMotionTurnsSpringsIntoSnap() {
        var reducedSpec: Any? = null
        var normalSpec: Any? = null

        rule.setContent {
            reducedSpec = run {
                var captured: Any? = null
                CompositionLocalProvider(LocalTactileMotion provides TactileMotion.Reduced) {
                    captured = TactileSpring.Bouncy.animatedSpec()
                }
                captured
            }
            normalSpec = run {
                var captured: Any? = null
                CompositionLocalProvider(LocalTactileMotion provides TactileMotion.Default) {
                    captured = TactileSpring.Bouncy.animatedSpec()
                }
                captured
            }
        }
        rule.waitForIdle()

        assertTrue(reducedSpec is SnapSpec<*>)
        assertTrue(normalSpec is SpringSpec<*>)
    }
}
