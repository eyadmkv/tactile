package com.eyadmkv.tactile.haptics

import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticPatternTest {

    @Test
    fun theDefaultPathPlaysTheConstantsTheLibraryDocuments() {
        // Written out here rather than read from HapticMapping, so the test fails if the pattern
        // and the documented mapping drift apart in either direction.
        val expectations = listOf(
            Triple(TactileHaptic.Selection, 24, HapticFeedbackConstants.CLOCK_TICK),
            Triple(TactileHaptic.Selection, 33, HapticFeedbackConstants.CLOCK_TICK),
            Triple(TactileHaptic.Selection, 34, HapticFeedbackConstants.SEGMENT_TICK),
            Triple(TactileHaptic.Tick, 33, HapticFeedbackConstants.CLOCK_TICK),
            Triple(TactileHaptic.Tick, 34, HapticFeedbackConstants.SEGMENT_FREQUENT_TICK),
            Triple(TactileHaptic.ImpactLight, 24, HapticFeedbackConstants.VIRTUAL_KEY),
            Triple(TactileHaptic.ImpactMedium, 24, HapticFeedbackConstants.CONTEXT_CLICK),
            Triple(TactileHaptic.ImpactHeavy, 24, HapticFeedbackConstants.LONG_PRESS),
            Triple(TactileHaptic.Success, 29, HapticFeedbackConstants.CLOCK_TICK),
            Triple(TactileHaptic.Success, 30, HapticFeedbackConstants.CONFIRM),
            Triple(TactileHaptic.Warning, 22, HapticFeedbackConstants.LONG_PRESS),
            Triple(TactileHaptic.Warning, 23, HapticFeedbackConstants.CONTEXT_CLICK),
            Triple(TactileHaptic.Warning, 36, HapticFeedbackConstants.CONTEXT_CLICK),
            Triple(TactileHaptic.Error, 29, HapticFeedbackConstants.LONG_PRESS),
            Triple(TactileHaptic.Error, 30, HapticFeedbackConstants.REJECT),
        )
        for ((event, level, constant) in expectations) {
            assertEquals(
                "$event at API $level",
                constant,
                HapticPattern.forEvent(event, level).constant,
            )
        }
    }

    @Test
    fun everyEventHasAPlayableConstantAtEverySupportedLevel() {
        for (level in 24..36) {
            for (event in TactileHaptic.entries) {
                val pattern = HapticPattern.forEvent(event, level)
                assertTrue("$event at API $level", pattern.constant >= 0)
            }
        }
    }

    @Test
    fun onlyTheNotificationEventsHaveAComposedEffect() {
        val withEffect = TactileHaptic.entries.filter { HapticPattern.forEvent(it, 34).hasCustomEffect }
        assertEquals(
            listOf(TactileHaptic.Success, TactileHaptic.Warning, TactileHaptic.Error),
            withEffect,
        )
        for (event in TactileHaptic.entries - withEffect.toSet()) {
            assertTrue("$event", HapticPattern.forEvent(event, 34).steps.isEmpty())
            assertEquals("$event", 0, HapticPattern.forEvent(event, 34).totalDurationMillis)
        }
    }

    @Test
    fun successIsAClickFollowedByATick() {
        val pattern = HapticPattern.forEvent(TactileHaptic.Success, 34)
        assertEquals(2, pattern.steps.size)
        assertEquals(
            HapticPrimitives.Primitive.Click,
            HapticPrimitives.forSharpness(pattern.steps[0].sharpness),
        )
        assertEquals(
            HapticPrimitives.Primitive.Tick,
            HapticPrimitives.forSharpness(pattern.steps[1].sharpness),
        )
        assertTrue("the second step is lighter", pattern.steps[1].intensity < pattern.steps[0].intensity)
    }

    @Test
    fun warningIsAThudFollowedByATick() {
        val pattern = HapticPattern.forEvent(TactileHaptic.Warning, 34)
        assertEquals(2, pattern.steps.size)
        assertEquals(
            HapticPrimitives.Primitive.Thud,
            HapticPrimitives.forSharpness(pattern.steps[0].sharpness),
        )
        assertEquals(
            HapticPrimitives.Primitive.Tick,
            HapticPrimitives.forSharpness(pattern.steps[1].sharpness),
        )
    }

    @Test
    fun errorIsTwoThuds() {
        val pattern = HapticPattern.forEvent(TactileHaptic.Error, 34)
        assertEquals(2, pattern.steps.size)
        for (step in pattern.steps) {
            assertEquals(
                HapticPrimitives.Primitive.Thud,
                HapticPrimitives.forSharpness(step.sharpness),
            )
        }
    }

    @Test
    fun aPatternLastsAsLongAsItsStepsAddUpTo() {
        for (event in TactileHaptic.entries) {
            val pattern = HapticPattern.forEvent(event, 34)
            assertEquals(
                "$event",
                pattern.steps.sumOf { it.durationMillis },
                pattern.totalDurationMillis,
            )
        }
    }

    @Test
    fun everyStepOfEveryPatternIsPlayable() {
        for (level in 24..36) {
            for (event in TactileHaptic.entries) {
                for (step in HapticPattern.forEvent(event, level).steps) {
                    assertTrue("$event duration", step.durationMillis > 0)
                    assertTrue("$event intensity", step.intensity in 0f..1f)
                    assertTrue("$event sharpness", step.sharpness in 0f..1f)
                }
            }
        }
    }

    @Test
    fun theFallbackFlagFollowsTheApiLevel() {
        assertTrue(HapticPattern.forEvent(TactileHaptic.Warning, 36).usesFallback)
        assertTrue(HapticPattern.forEvent(TactileHaptic.Selection, 33).usesFallback)
        assertFalse(HapticPattern.forEvent(TactileHaptic.Selection, 34).usesFallback)
        assertFalse(HapticPattern.forEvent(TactileHaptic.Success, 30).usesFallback)
        assertTrue(HapticPattern.forEvent(TactileHaptic.Success, 29).usesFallback)
        assertFalse(HapticPattern.forEvent(TactileHaptic.ImpactHeavy, 24).usesFallback)
    }

    @Test
    fun aStepRejectsValuesThePlatformCannotPlay() {
        assertRejected { HapticStep(durationMillis = 0, intensity = 0.5f) }
        assertRejected { HapticStep(durationMillis = 20, intensity = -0.1f) }
        assertRejected { HapticStep(durationMillis = 20, intensity = 1.1f) }
        assertRejected { HapticStep(durationMillis = 20, intensity = 0.5f, sharpness = 2f) }
        assertRejected { HapticStep(durationMillis = 20, intensity = Float.NaN) }
    }

    @Test
    fun aStepWithoutASharpnessSitsInTheMiddle() {
        val step = HapticStep(durationMillis = 20, intensity = 0.5f)
        assertEquals(HapticStep.DEFAULT_SHARPNESS, step.sharpness, 0f)
        assertEquals(HapticPrimitives.Primitive.Tick, HapticPrimitives.forSharpness(step.sharpness))
    }

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
        } catch (expected: IllegalArgumentException) {
            return
        }
        throw AssertionError("expected IllegalArgumentException")
    }
}
