package com.eyadmkv.tactile

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.haptics.UnprovidedTactileHaptics
import com.eyadmkv.tactile.motion.LocalTactileMotion
import com.eyadmkv.tactile.motion.TactileMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TactileDraggableTest {
    @get:Rule
    val rule = createComposeRule()

    private val haptics = FakeTactileHaptics()
    private lateinit var state: TactileDragState
    private lateinit var scope: CoroutineScope

    private fun setContent(
        reduceMotion: Boolean = false,
        spring: TactileSpring = TactileSpring.Interactive,
        enabled: Boolean = true,
        provideHaptics: Boolean = true,
    ) {
        rule.setContent {
            CompositionLocalProvider(
                if (provideHaptics) {
                    LocalTactileHaptics provides haptics
                } else {
                    LocalTactileHaptics provides UnprovidedTactileHaptics
                },
                LocalTactileMotion provides TactileMotion(reduceMotion = reduceMotion),
            ) {
                state = rememberTactileDragState(listOf(0.dp, 100.dp, 200.dp))
                scope = rememberCoroutineScope()
                Box(
                    Modifier
                        .size(100.dp)
                        .testTag(Tag)
                        .tactileDraggable(
                            state = state,
                            spring = spring,
                            axis = Orientation.Vertical,
                            enabled = enabled,
                        ),
                )
            }
        }
        rule.mainClock.autoAdvance = false
    }

    private fun advance(millis: Long) = rule.mainClock.advanceTimeBy(millis)

    private fun px(value: Dp): Float = with(rule.density) { value.toPx() }

    private fun ticks(): Int = haptics.events.count { it == TactileHaptic.Tick }

    @Test
    fun anchors_must_be_non_empty_and_strictly_ascending() {
        assertThrows(IllegalArgumentException::class.java) { TactileDragState(emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { TactileDragState(listOf(0.dp, 0.dp)) }
        assertThrows(IllegalArgumentException::class.java) { TactileDragState(listOf(50.dp, 10.dp)) }
    }

    @Test
    fun starts_on_the_first_anchor() {
        setContent()
        assertEquals(0, state.currentAnchor)
        assertEquals(0f, state.offset, 0.001f)
    }

    @Test
    fun release_past_the_midpoint_snaps_to_the_next_anchor() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 50.dp.toPx()))
            moveBy(Offset(0f, 50.dp.toPx()))
            up()
        }
        advance(2_000)

        assertEquals(1, state.currentAnchor)
        assertEquals(px(100.dp), state.offset, 0.5f)
    }

    @Test
    fun release_before_the_midpoint_returns_to_the_first_anchor() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 30.dp.toPx()))
            up()
        }
        advance(2_000)

        assertEquals(0, state.currentAnchor)
        assertEquals(0f, state.offset, 0.5f)
    }

    @Test
    fun a_tick_fires_each_time_an_anchor_is_crossed() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 60.dp.toPx()))
        }
        assertEquals("before the second anchor", 0, ticks())

        rule.onNodeWithTag(Tag).performTouchInput { moveBy(Offset(0f, 60.dp.toPx())) }
        assertEquals("crossed 100dp", 1, ticks())

        rule.onNodeWithTag(Tag).performTouchInput { moveBy(Offset(0f, 100.dp.toPx())) }
        assertEquals("crossed 200dp", 2, ticks())
        rule.onNodeWithTag(Tag).performTouchInput { cancel() }
    }

    @Test
    fun dragging_back_over_an_anchor_ticks_again() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 60.dp.toPx()))
            moveBy(Offset(0f, 60.dp.toPx()))
        }
        val afterForward = ticks()
        rule.onNodeWithTag(Tag).performTouchInput { moveBy(Offset(0f, -60.dp.toPx())) }

        assertEquals(afterForward + 1, ticks())
        rule.onNodeWithTag(Tag).performTouchInput { cancel() }
    }

    @Test
    fun pulling_past_the_first_anchor_is_rubber_banded() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, -60.dp.toPx()))
        }

        val travelled = px(60.dp)
        assertTrue("moved above the first anchor", state.offset < 0f)
        assertTrue("moved less than the finger", state.offset > -travelled)
        rule.onNodeWithTag(Tag).performTouchInput { up() }
        advance(2_000)
        assertEquals(0f, state.offset, 0.5f)
    }

    @Test
    fun the_accessibility_actions_move_between_anchors() {
        setContent()
        val actions = rule.onNodeWithTag(Tag).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        val next = actions.first { it.label == "Next position" }
        val previous = actions.first { it.label == "Previous position" }

        rule.runOnUiThread { assertFalse("no anchor before the first", previous.action()) }
        rule.runOnUiThread { assertTrue(next.action()) }
        advance(2_000)
        assertEquals(1, state.currentAnchor)
        assertEquals(px(100.dp), state.offset, 0.5f)

        rule.runOnUiThread { assertTrue(previous.action()) }
        advance(2_000)
        assertEquals(0, state.currentAnchor)
    }

    @Test
    fun disabled_ignores_drags_and_exposes_no_actions() {
        setContent(enabled = false)
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 80.dp.toPx()))
            up()
        }
        advance(2_000)

        assertEquals(0f, state.offset, 0.001f)
        assertEquals(0, ticks())
        val config = rule.onNodeWithTag(Tag).fetchSemanticsNode().config
        assertFalse(config.contains(SemanticsActions.CustomActions))
    }

    @Test
    fun animateToAnchor_rejects_an_out_of_range_index() {
        setContent()
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { state.animateToAnchor(3) }
        }
    }

    @Test
    fun a_bouncy_spring_overshoots_the_anchor() {
        setContent(spring = TactileSpring.Bouncy)
        val target = px(100.dp)
        rule.runOnUiThread { scope.launch { state.animateToAnchor(1) } }

        var peak = 0f
        repeat(120) {
            advance(16)
            peak = maxOf(peak, state.offset)
        }

        assertTrue("expected overshoot, peak was $peak for target $target", peak > target + 0.5f)
        assertEquals(target, state.offset, 0.5f)
    }

    @Test
    fun reduce_motion_reaches_the_anchor_without_overshoot() {
        setContent(reduceMotion = true, spring = TactileSpring.Bouncy)
        val target = px(100.dp)
        rule.runOnUiThread { scope.launch { state.animateToAnchor(1) } }

        var peak = 0f
        repeat(20) {
            advance(16)
            peak = maxOf(peak, state.offset)
        }

        assertTrue("peak was $peak for target $target", peak <= target + 0.01f)
        assertEquals(target, state.offset, 0.01f)
    }

    @Test
    fun a_drag_with_no_haptics_provider_still_moves() {
        setContent(provideHaptics = false)
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 120.dp.toPx()))
            up()
        }
        rule.mainClock.advanceTimeBy(2_000)

        assertEquals("the gesture must work with nothing provided", 1, state.currentAnchor)
        assertEquals(px(100.dp), state.offset, 0.5f)
    }

    private companion object {
        const val Tag = "drag"
    }
}
