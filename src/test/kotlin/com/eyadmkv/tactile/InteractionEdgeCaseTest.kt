package com.eyadmkv.tactile

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.haptics.TactileHaptic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The interaction cases that only show up once a component is interrupted, shared or chained.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InteractionEdgeCaseTest {
    @get:Rule
    val rule = createComposeRule()

    private val haptics = FakeTactileHaptics()

    @Test
    fun aSecondAnimationCancelsTheFirstInsteadOfRacingIt() {
        lateinit var state: TactileDragState
        lateinit var scope: CoroutineScope
        rule.setContent {
            CompositionLocalProvider(LocalTactileHaptics provides haptics) {
                state = rememberTactileDragState(listOf(0.dp, 100.dp, 200.dp))
                scope = rememberCoroutineScope()
            }
        }
        rule.mainClock.autoAdvance = false

        rule.runOnUiThread { scope.launch { state.animateToAnchor(2) } }
        repeat(3) { rule.mainClock.advanceTimeBy(16) }
        val midway = state.offset
        assertTrue("the first animation has moved", midway > 0f)

        // Interrupt it with a call in the other direction. If the first job kept running, the
        // offset would keep climbing to 200 dp instead of turning round.
        rule.runOnUiThread { scope.launch { state.animateToAnchor(0) } }
        var highestAfterInterrupt = state.offset
        repeat(200) {
            rule.mainClock.advanceTimeBy(16)
            highestAfterInterrupt = maxOf(highestAfterInterrupt, state.offset)
        }

        assertEquals(0, state.currentAnchor)
        assertEquals(0f, state.offset, 0.5f)
        assertTrue(
            "the interrupted animation did not carry on to its own target, peak was $highestAfterInterrupt",
            highestAfterInterrupt < 200f,
        )
    }

    @Test
    fun oneInteractionSourceCanDriveTwoComponents() {
        val source = MutableInteractionSource()
        var first = 0
        var second = 0
        rule.setContent {
            CompositionLocalProvider(LocalTactileHaptics provides haptics) {
                Column {
                    Box(
                        Modifier
                            .size(80.dp)
                            .testTag("first")
                            .tactileClickable(
                                onClick = { first++ },
                                interactionSource = source,
                            ),
                    )
                    Box(
                        Modifier
                            .size(80.dp)
                            .testTag("second")
                            .tactileClickable(
                                onClick = { second++ },
                                interactionSource = source,
                            ),
                    )
                }
            }
        }

        rule.onNodeWithTag("first").performClick()
        rule.waitForIdle()

        assertEquals("the pressed component is the one that clicked", 1, first)
        assertEquals("the other component did not click", 0, second)
        // Both components collect the shared source, so one press is one press for each of them.
        // That is what sharing a source means, and it is why the docs suggest one source per
        // component unless the two really are one control.
        assertEquals(2, haptics.events.size)
        assertTrue(haptics.events.all { it == TactileHaptic.ImpactLight })
    }

    @Test
    fun pressIsDeliveredBeforeReleaseAndTheClickHappensOnce() {
        val source = MutableInteractionSource()
        val order = mutableListOf<String>()
        var clicks = 0
        rule.setContent {
            CompositionLocalProvider(LocalTactileHaptics provides haptics) {
                LaunchedEffect(source) {
                    source.interactions.collect { interaction ->
                        when (interaction) {
                            is PressInteraction.Press -> order += "press"
                            is PressInteraction.Release -> order += "release"
                            else -> Unit
                        }
                    }
                }
                Box(
                    Modifier
                        .size(80.dp)
                        .testTag("target")
                        .tactileClickable(
                            onClick = {
                                clicks++
                                order += "click"
                            },
                            interactionSource = source,
                        ),
                )
            }
        }

        rule.onNodeWithTag("target").performClick()
        rule.waitForIdle()

        assertEquals(1, clicks)
        assertEquals("press", order.first())
        assertTrue("press comes before release", order.indexOf("press") < order.indexOf("release"))
        assertTrue("the click follows the press", order.indexOf("click") > order.indexOf("press"))
        assertEquals("one press, one release", 1, order.count { it == "release" })
    }

    @Test
    fun onClickLabelReachesTheAccessibilityNode() {
        rule.setContent {
            Box(
                Modifier
                    .size(80.dp)
                    .testTag("target")
                    .tactileClickable(
                        onClick = {},
                        onClickLabel = "Open settings",
                    ),
            )
        }

        val config = rule.onNodeWithTag("target").fetchSemanticsNode().config
        val action = config[SemanticsActions.OnClick]
        assertNotNull("the node has a click action", action)
        assertEquals("Open settings", action.label)
    }
}
