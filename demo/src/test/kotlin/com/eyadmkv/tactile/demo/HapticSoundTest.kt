package com.eyadmkv.tactile.demo

import com.eyadmkv.tactile.haptics.HapticPattern
import com.eyadmkv.tactile.haptics.TactileHaptic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The bench's sound has to follow the pattern the library reports, not a table of its own. These
 * assertions read the pattern and the samples side by side, so a change to a step shows up here.
 */
class HapticSoundTest {

    private val sampleRate = 44_100

    @Test
    fun aComposedPatternSoundsForItsTotalLength() {
        listOf(TactileHaptic.Success, TactileHaptic.Warning, TactileHaptic.Error).forEach { event ->
            val pattern = HapticPattern.forEvent(event, apiLevel = 34)
            assertTrue("$event has no composed effect to hear", pattern.hasCustomEffect)
            val expected = (pattern.totalDurationMillis * sampleRate / 1000).toLong()
            assertEquals("$event", expected, HapticSound.samplesFor(event, apiLevel = 34).size.toLong())
        }
    }

    @Test
    fun aConstantOnlyEventSoundsAsOneTransient() {
        val pattern = HapticPattern.forEvent(TactileHaptic.ImpactHeavy, apiLevel = 34)
        assertTrue("ImpactHeavy is meant to be the constant alone", !pattern.hasCustomEffect)
        assertEquals(
            (30 * sampleRate / 1000).toLong(),
            HapticSound.samplesFor(TactileHaptic.ImpactHeavy, 34).size.toLong(),
        )
    }

    @Test
    fun aLouderStepSoundsLouder() {
        // Success is a 0.8 step followed by a 0.6 one, so the first half must peak higher.
        val samples = HapticSound.samplesFor(TactileHaptic.Success, apiLevel = 34)
        val half = samples.size / 2
        val first = samples.take(half).maxOf { abs(it.toInt()) }
        val second = samples.drop(half).maxOf { abs(it.toInt()) }
        assertTrue("first step peaked at $first, second at $second", first > second)
    }

    @Test
    fun aCrisperStepSoundsHigher() {
        // Warning is 0.2 sharpness then 0.6, so the second step must cross zero more often.
        val samples = HapticSound.samplesFor(TactileHaptic.Warning, apiLevel = 34)
        val half = samples.size / 2
        fun crossings(part: List<Short>): Int = part.zipWithNext().count { (a, b) -> a < 0 && b >= 0 }
        val dull = crossings(samples.take(half))
        val crisp = crossings(samples.drop(half))
        assertTrue("dull step crossed $dull times, crisp step $crisp", crisp > dull)
    }

    @Test
    fun everyEventHasASound() {
        TactileHaptic.entries.forEach { event ->
            val samples = HapticSound.samplesFor(event, apiLevel = 34)
            assertTrue("$event produced no samples", samples.isNotEmpty())
            assertTrue("$event is silent", samples.any { it.toInt() != 0 })
        }
    }
}
