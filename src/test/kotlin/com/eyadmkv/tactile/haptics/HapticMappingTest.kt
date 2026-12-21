package com.eyadmkv.tactile.haptics

import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticMappingTest {

    private val api24 = 24
    private val api29 = 29
    private val api30 = 30
    private val api33 = 33
    private val api34 = 34
    private val api36 = 36

    @Test
    fun selectionUsesSegmentTickFromApi34AndClockTickBelow() {
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, HapticMapping.constantFor(TactileHaptic.Selection, api24))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, HapticMapping.constantFor(TactileHaptic.Selection, api33))
        assertEquals(HapticFeedbackConstants.SEGMENT_TICK, HapticMapping.constantFor(TactileHaptic.Selection, api34))
        assertEquals(HapticFeedbackConstants.SEGMENT_TICK, HapticMapping.constantFor(TactileHaptic.Selection, api36))
    }

    @Test
    fun tickUsesTheFrequentSegmentTickFromApi34() {
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, HapticMapping.constantFor(TactileHaptic.Tick, api29))
        assertEquals(
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK,
            HapticMapping.constantFor(TactileHaptic.Tick, api34),
        )
    }

    @Test
    fun impactsAscendFromVirtualKeyToLongPress() {
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, HapticMapping.constantFor(TactileHaptic.ImpactLight, api24))
        assertEquals(
            HapticFeedbackConstants.CONTEXT_CLICK,
            HapticMapping.constantFor(TactileHaptic.ImpactMedium, api24),
        )
        assertEquals(HapticFeedbackConstants.LONG_PRESS, HapticMapping.constantFor(TactileHaptic.ImpactHeavy, api24))
    }

    @Test
    fun successAndErrorUseConfirmAndRejectFromApi30() {
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, HapticMapping.constantFor(TactileHaptic.Success, api29))
        assertEquals(HapticFeedbackConstants.CONFIRM, HapticMapping.constantFor(TactileHaptic.Success, api30))

        assertEquals(HapticFeedbackConstants.LONG_PRESS, HapticMapping.constantFor(TactileHaptic.Error, api29))
        assertEquals(HapticFeedbackConstants.REJECT, HapticMapping.constantFor(TactileHaptic.Error, api30))
    }

    @Test
    fun warningIsAlwaysAFallbackBecauseAndroidHasNoWarningEffect() {
        assertTrue(HapticMapping.isFallback(TactileHaptic.Warning, api24))
        assertTrue(HapticMapping.isFallback(TactileHaptic.Warning, api30))
        assertTrue(HapticMapping.isFallback(TactileHaptic.Warning, api36))
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, HapticMapping.constantFor(TactileHaptic.Warning, api36))
    }

    @Test
    fun fallbacksFollowTheApiLevel() {
        val at24 = HapticMapping.fallbacks(api24)
        assertTrue(at24.containsAll(setOf(TactileHaptic.Selection, TactileHaptic.Tick)))
        assertTrue(at24.containsAll(setOf(TactileHaptic.Success, TactileHaptic.Error, TactileHaptic.Warning)))
        assertFalse(at24.contains(TactileHaptic.ImpactLight))

        val at34 = HapticMapping.fallbacks(api34)
        assertFalse(at34.contains(TactileHaptic.Selection))
        assertFalse(at34.contains(TactileHaptic.Tick))
        assertFalse(at34.contains(TactileHaptic.Success))
        assertFalse(at34.contains(TactileHaptic.Error))
        assertEquals(setOf(TactileHaptic.Warning), at34)
    }

    @Test
    fun everyEventMapsToAConstantAtEverySupportedLevel() {
        for (level in 24..36) {
            for (type in TactileHaptic.entries) {
                val constant = HapticMapping.constantFor(type, level)
                assertTrue("$type at API $level", constant >= 0)
            }
        }
    }
}
