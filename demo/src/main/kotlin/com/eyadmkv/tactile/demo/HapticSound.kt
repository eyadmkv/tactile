package com.eyadmkv.tactile.demo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.eyadmkv.tactile.haptics.HapticPattern
import com.eyadmkv.tactile.haptics.HapticStep
import com.eyadmkv.tactile.haptics.TactileHaptic
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Plays an event as a short tone, so a person without an actuator can hear that two events are
 * different and that a pattern repeats the way it claims.
 *
 * The tone is a translation of the pattern the library reports for this device, not a second
 * description of the event. Every axis the pattern has is one axis of the sound:
 *
 * - [HapticStep.sharpness] sets the timbre. A dull step is a low, slow tone and a crisp step is a
 *   high, short one, the same reading the KDoc gives the axis: a click, a tick, a thud.
 * - [HapticStep.intensity] sets the level, so a step at 1.0 is twice as loud as one at 0.5.
 * - [HapticStep.durationMillis] sets the length, and the steps play one after another in order, so
 *   a two step pattern is heard as two transients with the gap the pattern describes.
 *
 * Events with no composed effect are the constant alone. Those have no steps and no intensity, so
 * they play a single short transient whose pitch comes from the constant the pattern names, which
 * means the same event sounds different on an API level where the constant falls back, exactly as
 * it feels different.
 */
internal object HapticSound {

    private const val SAMPLE_RATE = 44_100

    /** The pattern for [event] on this device, as 16 bit mono PCM. */
    internal fun samplesFor(event: TactileHaptic, apiLevel: Int = android.os.Build.VERSION.SDK_INT): ShortArray {
        val pattern = HapticPattern.forEvent(event, apiLevel)
        val segments = if (pattern.hasCustomEffect) {
            pattern.steps.map { step -> segment(step) }
        } else {
            listOf(segment(pattern.constant))
        }
        val total = segments.sumOf { it.size }
        val samples = ShortArray(total)
        var offset = 0
        segments.forEach { segment ->
            segment.copyInto(samples, offset)
            offset += segment.size
        }
        return samples
    }

    /** A step as a tone: sharpness is the timbre, intensity the level, duration the length. */
    private fun segment(step: HapticStep): ShortArray {
        val hertz = 180.0 + 1_400.0 * step.sharpness
        val decay = 90.0 - 70.0 * step.sharpness
        return tone(hertz = hertz, milliseconds = step.durationMillis, amplitude = step.intensity.toDouble(), decay = decay)
    }

    /**
     * The constant-only case. The constant is the whole effect, so it gets one transient: a fixed
     * length and level, and a pitch taken from the constant itself so two constants do not sound
     * alike.
     */
    private fun segment(constant: Int): ShortArray {
        val hertz = 200.0 + 80.0 * (constant % 12)
        return tone(hertz = hertz, milliseconds = 30, amplitude = 0.45, decay = 60.0)
    }

    private fun tone(hertz: Double, milliseconds: Int, amplitude: Double, decay: Double): ShortArray {
        val count = SAMPLE_RATE * milliseconds / 1000
        val samples = ShortArray(count)
        for (index in 0 until count) {
            val seconds = index.toDouble() / SAMPLE_RATE
            val envelope = exp(-decay * seconds)
            samples[index] = (sin(2.0 * PI * hertz * seconds) * envelope * amplitude * Short.MAX_VALUE)
                .toInt()
                .toShort()
        }
        return samples
    }

    /** Plays [event] and returns at once. Silent when the device has no audio output. */
    internal fun play(event: TactileHaptic) {
        val samples = samplesFor(event)
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
        } catch (error: RuntimeException) {
            return
        }
        try {
            track.write(samples, 0, samples.size)
            track.play()
        } catch (error: RuntimeException) {
            track.release()
            return
        }
        // The longest pattern is under 200 ms; releasing sooner would cut it off.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            runCatching { track.release() }
        }, 600)
    }
}
