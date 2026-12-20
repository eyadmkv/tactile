package com.eyadmkv.tactile

import com.eyadmkv.tactile.haptics.HapticCapabilities
import com.eyadmkv.tactile.haptics.HapticSink
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.haptics.TactileHaptics
import com.eyadmkv.tactile.haptics.TactileHapticsConfig

// Records what a component asked to play, so tests can assert on it without a device.
// Each instance keeps its own log, so a test never sees another test's events.
internal class FakeTactileHaptics(
    private val recorder: RecordingHapticSink = RecordingHapticSink(),
) : TactileHaptics(recorder, TactileHapticsConfig()) {

    val events: List<TactileHaptic> get() = recorder.events

    override fun perform(type: TactileHaptic): Boolean {
        recorder.events += type
        return true
    }
}

internal class RecordingHapticSink : HapticSink {
    val events: MutableList<TactileHaptic> = mutableListOf()

    override val capabilities: HapticCapabilities = HapticCapabilities(
        apiLevel = 34,
        hasVibrator = true,
        hasAmplitudeControl = true,
        primitivesSupported = true,
        eventsUsingFallback = emptySet(),
    )

    override fun perform(type: TactileHaptic): Boolean {
        events += type
        return true
    }
}
