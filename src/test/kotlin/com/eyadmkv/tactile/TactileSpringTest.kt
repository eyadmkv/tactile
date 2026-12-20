package com.eyadmkv.tactile

import androidx.compose.animation.core.SpringSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TactileSpringTest {

    @Test
    fun appleWorkedExampleConvertsToAppleFigures() {
        // Apple documents Spring(duration: 0.5, bounce: 0.3) as mass 1.0, stiffness 157.9, damping 17.6.
        val spring = TactileSpring.from(duration = 0.5f, bounce = 0.3f)

        assertEquals(0.7f, spring.dampingRatio, 0.0001f)
        assertEquals(157.91f, spring.stiffness, 0.05f)
        assertEquals(17.59f, spring.damping, 0.05f)
    }

    @Test
    fun responseDampingFactoryUsesTheSameConversion() {
        val spring = TactileSpring.of(response = 0.5f, damping = 0.825f)

        assertEquals(157.91f, spring.stiffness, 0.05f)
        assertEquals(20.73f, spring.damping, 0.05f)
        assertEquals(0.825f, spring.dampingRatio, 0f)
    }

    @Test
    fun presetTableMatchesTheReadme() {
        // Every row of the README table: stiffness and damping ratio. The README cannot drift
        // away from the presets without failing here.
        assertRow(TactileSpring.Smooth, stiffness = 157.9f, dampingRatio = 1.00f)
        assertRow(TactileSpring.Snappy, stiffness = 157.9f, dampingRatio = 0.85f)
        assertRow(TactileSpring.Bouncy, stiffness = 157.9f, dampingRatio = 0.70f)
        assertRow(TactileSpring.Interactive, stiffness = 1754.6f, dampingRatio = 0.86f)
        assertRow(TactileSpring.Soft, stiffness = 61.7f, dampingRatio = 1.00f)
        assertRow(TactileSpring.Elastic, stiffness = 130.5f, dampingRatio = 0.45f)
    }

    private fun assertRow(spring: TactileSpring, stiffness: Float, dampingRatio: Float) {
        assertEquals(stiffness, spring.stiffness, 0.1f)
        assertEquals(dampingRatio, spring.dampingRatio, 0.0001f)
    }

    @Test
    fun presetsCarryAppleNumbers() {
        assertEquals(0.5f, TactileSpring.Smooth.response, 0f)
        assertEquals(1.0f, TactileSpring.Smooth.dampingRatio, 0f)

        assertEquals(0.5f, TactileSpring.Snappy.response, 0f)
        assertEquals(0.85f, TactileSpring.Snappy.dampingRatio, 0f)

        assertEquals(0.5f, TactileSpring.Bouncy.response, 0f)
        assertEquals(0.7f, TactileSpring.Bouncy.dampingRatio, 0f)

        assertEquals(0.15f, TactileSpring.Interactive.response, 0f)
        assertEquals(0.86f, TactileSpring.Interactive.dampingRatio, 0f)

        // Tactile's own presets, not Apple's.
        assertEquals(0.8f, TactileSpring.Soft.response, 0f)
        assertEquals(1.0f, TactileSpring.Soft.dampingRatio, 0f)

        assertEquals(0.55f, TactileSpring.Elastic.response, 0f)
        assertEquals(0.45f, TactileSpring.Elastic.dampingRatio, 0f)
    }

    @Test
    fun softIsSlowerThanSmoothRatherThanTheSameSpringRenamed() {
        assertTrue(TactileSpring.Soft.stiffness < TactileSpring.Smooth.stiffness / 2f)
        assertTrue(TactileSpring.Soft.settlingDuration > TactileSpring.Smooth.settlingDuration * 1.4f)
    }

    @Test
    fun overshootMatchesTheAnalyticPeak() {
        assertEquals(0.046f, TactileSpring.Bouncy.overshoot, 0.002f)
        assertEquals(0.006f, TactileSpring.Snappy.overshoot, 0.002f)
        assertEquals(0f, TactileSpring.Smooth.overshoot, 0f)
        assertEquals(0.205f, TactileSpring.Elastic.overshoot, 0.005f)
        assertEquals(0.005f, TactileSpring.Interactive.overshoot, 0.002f)
    }

    @Test
    fun settlingDurationIsInTheRightNeighbourhood() {
        assertEquals(0.52f, TactileSpring.Bouncy.settlingDuration, 0.02f)
        assertEquals(0.43f, TactileSpring.Snappy.settlingDuration, 0.02f)
        assertEquals(0.53f, TactileSpring.Smooth.settlingDuration, 0.02f)
        assertEquals(0.85f, TactileSpring.Soft.settlingDuration, 0.03f)
        assertEquals(0.90f, TactileSpring.Elastic.settlingDuration, 0.05f)
        assertEquals(0.13f, TactileSpring.Interactive.settlingDuration, 0.01f)
    }

    @Test
    fun bounceRoundTripsThroughTheDampingRatio() {
        assertEquals(0.3f, TactileSpring.from(0.5f, 0.3f).bounce, 0.0001f)
        assertEquals(0f, TactileSpring.from(0.5f, 0f).bounce, 0.0001f)
        // A negative bounce is an over-damped spring.
        assertEquals(-0.3f, TactileSpring.from(0.5f, -0.3f).bounce, 0.0001f)
    }

    @Test
    fun durationIsTheResponse() {
        assertEquals(0.42f, TactileSpring.of(0.42f, 0.8f).duration, 0f)
    }

    @Test
    fun specCarriesTheParametersToCompose() {
        val spec = TactileSpring.Bouncy.spec() as SpringSpec<Float>

        assertEquals(TactileSpring.Bouncy.dampingRatio, spec.dampingRatio, 0f)
        assertEquals(TactileSpring.Bouncy.stiffness, spec.stiffness, 0f)
    }

    @Test
    fun genericSpecKeepsTheVisibilityThreshold() {
        val spec = TactileSpring.Snappy.spec(visibilityThreshold = 0.5f) as SpringSpec<Float>

        assertEquals(0.5f, spec.visibilityThreshold)
        assertEquals(TactileSpring.Snappy.stiffness, spec.stiffness, 0f)
    }

    @Test
    fun withCopyReturnsANewSpring() {
        val spring = TactileSpring.Bouncy.withResponse(0.3f).withDampingRatio(0.9f)

        assertEquals(0.3f, spring.response, 0f)
        assertEquals(0.9f, spring.dampingRatio, 0f)
        assertEquals(TactileSpring.Bouncy, TactileSpring.Bouncy.withResponse(0.5f))
    }

    @Test
    fun invalidParametersAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { TactileSpring.of(0f, 0.5f) }
        assertThrows(IllegalArgumentException::class.java) { TactileSpring.of(-1f, 0.5f) }
        assertThrows(IllegalArgumentException::class.java) { TactileSpring.of(0.5f, -0.1f) }
        assertThrows(IllegalArgumentException::class.java) { TactileSpring.from(0.5f, -1f) }
        assertThrows(IllegalArgumentException::class.java) { TactileSpring.from(0.5f, 1.5f) }
    }

    @Test
    fun overDampedSpringsDoNotOvershoot() {
        val spring = TactileSpring.of(0.5f, 1.6f)

        assertEquals(0f, spring.overshoot, 0f)
        assertTrue(spring.settlingDuration > 0f)
    }
}
