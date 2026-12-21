package com.eyadmkv.tactile

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eyadmkv.tactile.haptics.TactileHaptics
import com.eyadmkv.tactile.haptics.rememberCurrentTactileHaptics
import com.eyadmkv.tactile.motion.LocalTactileMotion
import com.eyadmkv.tactile.motion.TactileMotion
import com.eyadmkv.tactile.motion.animatedSpec
import org.junit.Assert.assertEquals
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

    @Test
    fun hapticsWorkWithoutAProvider() {
        var resolved: TactileHaptics? = null
        rule.setContent { resolved = rememberCurrentTactileHaptics() }
        rule.waitForIdle()

        assertTrue("a component with no provider must still get real haptics", resolved!!.config.enabled)
        assertNotSame(TactileHaptics.Disabled, resolved)
    }

    @Test
    fun aDragDoesNotRecomposeTheContent() {
        var compositions = 0
        rule.setContent {
            val state = rememberTactileDragState(listOf(0.dp, 100.dp))
            Box(
                Modifier
                    .size(200.dp)
                    .testTag("drag")
                    .tactileDraggable(state),
            ) {
                compositions++
                Box(Modifier.fillMaxSize())
            }
        }
        rule.waitForIdle()
        val before = compositions

        rule.onNodeWithTag("drag").performTouchInput { down(center) }
        rule.waitForIdle()
        val afterDown = compositions
        rule.onNodeWithTag("drag").performTouchInput {
            moveBy(Offset(0f, 40.dp.toPx()))
            moveBy(Offset(0f, 40.dp.toPx()))
        }
        rule.mainClock.advanceTimeBy(200)
        rule.waitForIdle()
        val afterDrag = compositions
        rule.onNodeWithTag("drag").performTouchInput { up() }
        rule.mainClock.advanceTimeBy(800)
        rule.waitForIdle()
        val afterSettle = compositions

        // Moving must not recompose anything: the offset is applied in the layer.
        assertEquals("a drag must not recompose the content it moves", before, afterDown)
        assertEquals("a drag must not recompose the content it moves", before, afterDrag)
        // Releasing settles on an anchor, which is public state and changes once.
        assertTrue(
            "releasing may update the anchor once, but no more: before=$before afterSettle=$afterSettle",
            afterSettle - before <= 1,
        )
    }

    @Test
    fun aSpringOffsetDoesNotRecomposeTheContentWhileItMoves() {
        var target by mutableStateOf(IntOffset.Zero)
        var compositions = 0
        rule.setContent {
            Box(
                Modifier
                    .size(200.dp)
                    .springOffset(target, TactileSpring.Bouncy),
            ) {
                compositions++
                Box(Modifier.fillMaxSize())
            }
        }
        rule.waitForIdle()

        // Retargeting recomposes the content once, which is expected. The flight itself must not.
        rule.runOnUiThread { target = IntOffset(120, 0) }
        rule.mainClock.advanceTimeBy(32)
        rule.waitForIdle()
        val afterRetarget = compositions

        repeat(12) {
            rule.mainClock.advanceTimeBy(16)
            rule.waitForIdle()
        }

        assertEquals("the flight must not recompose the content", afterRetarget, compositions)
    }
}
