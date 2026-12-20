package com.eyadmkv.tactile.demo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.eyadmkv.tactile.haptics.TactileHaptic
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Plays an event as a short tone, so a person without an actuator can hear that two events are
 * different and that a pattern repeats the way it claims.
 *
 * This is an approximation, not the waveform. The library describes an event as a semantic name and
 * maps it to a platform constant inside its own module, so there is no pattern data for the demo to
 * read. The numbers below stand in for the weight and length of each event, and the screen says so.
 * A public pattern description in the library would let this be the real thing.
 */
internal object HapticSound {

    private const val SAMPLE_RATE = 44_100

    private class Voice(val hz: Double, val ms: Int, val amplitude: Double, val decay: Double)

    private fun voiceFor(event: TactileHaptic): Voice = when (event) {
        TactileHaptic.Selection -> Voice(1_320.0, 18, 0.20, 60.0)
        TactileHaptic.Tick -> Voice(1_760.0, 12, 0.14, 90.0)
        TactileHaptic.ImpactLight -> Voice(320.0, 40, 0.32, 45.0)
        TactileHaptic.ImpactMedium -> Voice(220.0, 60, 0.44, 32.0)
        TactileHaptic.ImpactHeavy -> Voice(140.0, 90, 0.58, 22.0)
        TactileHaptic.Success -> Voice(660.0, 70, 0.34, 28.0)
        TactileHaptic.Warning -> Voice(420.0, 90, 0.38, 20.0)
        TactileHaptic.Error -> Voice(180.0, 120, 0.52, 16.0)
    }

    /** The tone for [event], as 16 bit mono PCM. */
    internal fun samplesFor(event: TactileHaptic): ShortArray {
        val voice = voiceFor(event)
        val count = SAMPLE_RATE * voice.ms / 1000
        val samples = ShortArray(count)
        for (index in 0 until count) {
            val seconds = index.toDouble() / SAMPLE_RATE
            val envelope = exp(-voice.decay * seconds)
            samples[index] = (sin(2.0 * PI * voice.hz * seconds) * envelope * voice.amplitude * Short.MAX_VALUE)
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
        // The clip is at most 120 ms; releasing later would cut it off, never releasing would leak.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            runCatching { track.release() }
        }, 400)
    }
}
