package com.eyadmkv.tactile.demo

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eyadmkv.tactile.TactileSpring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.max

/**
 * Drives real Compose animations with Tactile's specs on a device.
 *
 * The JVM tests can check the numbers a spring reports. Only a running animation proves that the
 * spec those numbers produce actually moves a value to its target and stops there.
 */
@RunWith(AndroidJUnit4::class)
class SpringMotionTest {

    @get:Rule
    val rule = createComposeRule()

    private val target = 400f

    @Test
    fun snappyArrivesAtTheTargetAndStaysThere() {
        val trace = animate(listOf(TactileSpring.Snappy)).single()

        assertEquals(target, trace.last, 1f)
        assertTrue("the spring never moved", trace.peak > 1f)
    }

    @Test
    fun bouncyOvershootsAndSmoothDoesNot() {
        val traces = animate(listOf(TactileSpring.Bouncy, TactileSpring.Smooth))
        val bouncy = traces[0]
        val smooth = traces[1]

        assertTrue(
            "Bouncy peaked at ${bouncy.peak}, which is not past the target $target",
            bouncy.peak > target + 1f,
        )
        assertTrue(
            "Smooth peaked at ${smooth.peak}, which is past the target $target",
            smooth.peak <= target + 1f,
        )
    }

    @Test
    fun everyPresetSettlesOnTheTarget() {
        val springs = listOf(
            TactileSpring.Smooth,
            TactileSpring.Snappy,
            TactileSpring.Bouncy,
            TactileSpring.Soft,
            TactileSpring.Elastic,
            TactileSpring.Interactive,
        )
        val traces = animate(springs)

        assertEquals(springs.size, traces.size)
        traces.forEachIndexed { index, trace ->
            val spring = springs[index]
            assertEquals(
                "response ${spring.response}, damping ${spring.dampingRatio}",
                target,
                trace.last,
                1f,
            )
        }
    }

    private class Trace(val last: Float, val peak: Float)

    /**
     * Runs each spring in turn on the same animatable and records where it ended and how far past
     * the target it went. One composition, because the rule only takes one.
     */
    private fun animate(springs: List<TactileSpring>): List<Trace> {
        val traces = mutableListOf<Trace>()
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val offset = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                springs.forEach { spring ->
                    offset.snapTo(0f)
                    var peak = 0f
                    offset.animateTo(target, spring.spec()) {
                        peak = max(peak, value)
                    }
                    traces.add(Trace(last = offset.value, peak = peak))
                }
            }
        }
        // Six presets, one after another, so the clock has to cover their sum and not one of them.
        repeat(600) { rule.mainClock.advanceTimeBy(16) }
        rule.waitForIdle()
        return traces
    }
}
