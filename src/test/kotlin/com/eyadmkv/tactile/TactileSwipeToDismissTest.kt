package com.eyadmkv.tactile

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
import androidx.compose.ui.test.swipe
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TactileSwipeToDismissTest {
    @get:Rule
    val rule = createComposeRule()

    private val haptics = FakeTactileHaptics()
    private lateinit var state: TactileSwipeState
    private lateinit var scope: CoroutineScope
    private var dismissCount = 0

    private fun setContent(
        reduceMotion: Boolean = false,
        enabled: Boolean = true,
        haptic: TactileHaptic? = TactileHaptic.ImpactLight,
        dismissActionLabel: String = "Dismiss",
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
                state = rememberTactileSwipeState()
                scope = rememberCoroutineScope()
                Box(
                    Modifier
                        .size(200.dp)
                        .testTag(Tag)
                        .tactileSwipeToDismiss(
                            state = state,
                            onDismiss = { dismissCount++ },
                            enabled = enabled,
                            haptic = haptic,
                            dismissActionLabel = dismissActionLabel,
                        ),
                )
            }
        }
        rule.mainClock.autoAdvance = false
    }

    private fun advance(millis: Long) = rule.mainClock.advanceTimeBy(millis)

    @Test
    fun haptic_fires_once_when_the_threshold_is_crossed() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(30.dp.toPx(), 0f))
            moveBy(Offset(30.dp.toPx(), 0f))
        }
        assertTrue("below the 80dp threshold", haptics.events.isEmpty())

        rule.onNodeWithTag(Tag).performTouchInput { moveBy(Offset(40.dp.toPx(), 0f)) }
        assertEquals(listOf(TactileHaptic.ImpactLight), haptics.events)

        rule.onNodeWithTag(Tag).performTouchInput { moveBy(Offset(20.dp.toPx(), 0f)) }
        assertEquals("no second event while still past the threshold", 1, haptics.events.size)
        rule.onNodeWithTag(Tag).performTouchInput { cancel() }
    }

    @Test
    fun release_past_the_threshold_dismisses_and_fires_the_haptic_again() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            swipe(
                start = center,
                end = center + Offset(120.dp.toPx(), 0f),
                durationMillis = 1_000,
            )
        }
        advance(2_000)

        assertEquals(1, dismissCount)
        assertTrue(state.isDismissed)
        assertEquals(1f, state.progress, 0.01f)
        assertEquals(listOf(TactileHaptic.ImpactLight, TactileHaptic.ImpactLight), haptics.events)
    }

    @Test
    fun a_fast_short_swipe_dismisses_by_velocity() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            swipe(
                start = center,
                end = center + Offset(60.dp.toPx(), 0f),
                durationMillis = 40,
            )
        }
        advance(2_000)

        assertEquals(1, dismissCount)
        assertTrue(state.isDismissed)
        assertEquals("only the dismiss event, the threshold was never crossed", 1, haptics.events.size)
    }

    @Test
    fun a_slow_short_swipe_settles_back_without_dismissing() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            swipe(
                start = center,
                end = center + Offset(30.dp.toPx(), 0f),
                durationMillis = 1_000,
            )
        }
        advance(2_000)

        assertEquals(0, dismissCount)
        assertFalse(state.isDismissed)
        assertEquals(0f, state.offset, 0.001f)
        assertTrue(haptics.events.isEmpty())
    }

    @Test
    fun disabled_ignores_the_gesture_and_exposes_no_dismiss_action() {
        setContent(enabled = false)
        rule.onNodeWithTag(Tag).performTouchInput {
            swipe(start = center, end = center + Offset(150.dp.toPx(), 0f), durationMillis = 100)
        }
        advance(2_000)

        assertEquals(0, dismissCount)
        assertEquals(0f, state.offset, 0.001f)
        assertTrue(haptics.events.isEmpty())
        val config = rule.onNodeWithTag(Tag).fetchSemanticsNode().config
        assertFalse(config.contains(SemanticsActions.CustomActions))
    }

    @Test
    fun the_dismiss_accessibility_action_dismisses_without_a_gesture() {
        setContent()
        val actions = rule.onNodeWithTag(Tag).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        val dismiss = actions.first { it.label == "Dismiss" }

        rule.runOnUiThread { assertTrue(dismiss.action()) }
        advance(2_000)

        assertEquals(1, dismissCount)
        assertTrue(state.isDismissed)
        assertEquals(listOf(TactileHaptic.ImpactLight), haptics.events)
    }

    @Test
    fun a_null_haptic_dismisses_silently() {
        setContent(haptic = null)
        rule.onNodeWithTag(Tag).performTouchInput {
            swipe(start = center, end = center + Offset(120.dp.toPx(), 0f), durationMillis = 1_000)
        }
        advance(2_000)

        assertEquals(1, dismissCount)
        assertTrue(haptics.events.isEmpty())
    }

    @Test
    fun reduce_motion_finishes_the_dismiss_within_the_short_tween() {
        setContent(reduceMotion = true)
        val actions = rule.onNodeWithTag(Tag).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        val dismiss = actions.first { it.label == "Dismiss" }

        rule.runOnUiThread { dismiss.action() }
        advance(40)
        assertFalse("still travelling at 40ms", state.isDismissed)
        advance(200)

        assertTrue(state.isDismissed)
        assertEquals(1, dismissCount)
    }

    @Test
    fun reduce_motion_settles_back_without_overshoot() {
        setContent(reduceMotion = true)
        rule.onNodeWithTag(Tag).performTouchInput {
            swipe(start = center, end = center + Offset(40.dp.toPx(), 0f), durationMillis = 1_000)
        }
        var minimum = state.offset
        repeat(20) {
            advance(16)
            minimum = minOf(minimum, state.offset)
        }

        assertEquals(0f, state.offset, 0.001f)
        assertTrue("offset must not cross zero", minimum >= -0.001f)
    }

    @Test
    fun reset_clears_the_dismissed_state() {
        setContent()
        val actions = rule.onNodeWithTag(Tag).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        rule.runOnUiThread { actions.first { it.label == "Dismiss" }.action() }
        advance(2_000)
        assertTrue(state.isDismissed)

        rule.runOnUiThread { scope.launch { state.reset() } }
        advance(2_000)

        assertFalse(state.isDismissed)
        assertEquals(0f, state.offset, 0.001f)
    }

    @Test
    fun the_dismiss_action_uses_the_callers_label() {
        setContent(dismissActionLabel = "Archive")
        val actions = rule.onNodeWithTag(Tag).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertTrue(
            "expected an Archive action, got ${actions.map { it.label }}",
            actions.any { it.label == "Archive" },
        )
        assertFalse(actions.any { it.label == "Dismiss" })
    }

    @Test
    fun the_dismiss_action_defaults_to_dismiss() {
        setContent()
        val actions = rule.onNodeWithTag(Tag).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertTrue(actions.any { it.label == "Dismiss" })
    }

    @Test
    fun a_swipe_with_no_haptics_provider_still_dismisses() {
        setContent(provideHaptics = false)
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(120.dp.toPx(), 0f))
            up()
        }
        rule.mainClock.advanceTimeBy(2_000)

        assertEquals("the gesture must work with nothing provided", 1, dismissCount)
        assertTrue(state.isDismissed)
    }

    private companion object {
        const val Tag = "swipe"
    }
}
