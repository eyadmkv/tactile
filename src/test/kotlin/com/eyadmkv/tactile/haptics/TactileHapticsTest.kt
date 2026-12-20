package com.eyadmkv.tactile.haptics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TactileHapticsTest {

    private class RecordingSink(
        override val capabilities: HapticCapabilities = HapticCapabilities(
            apiLevel = 34,
            hasVibrator = true,
            hasAmplitudeControl = true,
            primitivesSupported = true,
            eventsUsingFallback = setOf(TactileHaptic.Warning),
        ),
        private val result: Boolean = true,
    ) : HapticSink {
        val played = mutableListOf<TactileHaptic>()

        override fun perform(type: TactileHaptic): Boolean {
            played += type
            return result
        }
    }

    @Test
    fun namedMethodsMapToTheirEvents() {
        val sink = RecordingSink()
        val haptics = TactileHaptics(sink, TactileHapticsConfig())

        haptics.selection()
        haptics.tick()
        haptics.impactLight()
        haptics.impactMedium()
        haptics.impactHeavy()
        haptics.success()
        haptics.warning()
        haptics.error()

        assertEquals(TactileHaptic.entries, sink.played)
    }

    @Test
    fun disabledConfigPlaysNothingAndReportsFalse() {
        val sink = RecordingSink()
        val haptics = TactileHaptics(sink, TactileHapticsConfig(enabled = false))

        assertFalse(haptics.impactMedium())
        assertFalse(haptics.success())
        assertTrue(sink.played.isEmpty())
    }

    @Test
    fun performReportsWhatTheSinkAccepted() {
        val accepted = TactileHaptics(RecordingSink(result = true), TactileHapticsConfig())
        val declined = TactileHaptics(RecordingSink(result = false), TactileHapticsConfig())

        assertTrue(accepted.perform(TactileHaptic.Tick))
        assertFalse(declined.perform(TactileHaptic.Tick))
    }

    @Test
    fun capabilitiesComeFromTheSink() {
        val haptics = TactileHaptics(RecordingSink(), TactileHapticsConfig())

        assertEquals(34, haptics.capabilities.apiLevel)
        assertTrue(haptics.capabilities.hasVibrator)
        assertFalse(haptics.capabilities.isFullySupported)
    }

    @Test
    fun theDefaultInstanceIsInert() {
        assertFalse(TactileHaptics.Disabled.impactHeavy())
        assertFalse(TactileHaptics.Disabled.capabilities.hasVibrator)
        assertTrue(TactileHaptics.Disabled.capabilities.eventsUsingFallback.contains(TactileHaptic.Warning))
    }
}
