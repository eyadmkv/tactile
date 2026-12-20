package com.eyadmkv.tactile.haptics

import androidx.compose.runtime.Immutable

/**
 * The haptic events Tactile can play.
 *
 * The vocabulary follows iOS, where the system offers impact (light, medium, heavy), selection,
 * and notification (success, warning, error) feedback. [Tick] is Tactile's addition for threshold
 * crossings during a drag, which iOS expresses through selection feedback but which Android has a
 * better constant for.
 *
 * Haptics are never the only signal for anything: every component that plays one also changes
 * something visible and reports it to accessibility services.
 */
public enum class TactileHaptic {
    /** Moving through discrete values: a picker row, a segmented control, a slider detent. */
    Selection,

    /** Crossing a threshold during a drag or a long press. Lighter and more frequent than [Selection]. */
    Tick,

    /** A small, light collision: a button press, a chip. */
    ImpactLight,

    /** A moderate collision: a card landing, a toggle flipping. */
    ImpactMedium,

    /** A heavy collision: a sheet slamming home, a destructive action. */
    ImpactHeavy,

    /** An action succeeded. */
    Success,

    /** Something needs attention but did not fail. */
    Warning,

    /** An action failed. */
    Error,
}

/**
 * What this device can do, and which events are running on a fallback.
 *
 * The haptics bench in the demo app prints this, so a person can see why an event feels different
 * on their phone.
 *
 * @property apiLevel the device's [android.os.Build.VERSION.SDK_INT].
 * @property hasVibrator whether the device reports a vibrator at all.
 * @property hasAmplitudeControl whether the vibrator can vary intensity, not just on and off.
 * @property primitivesSupported whether the device supports the composed haptic primitives that
 * custom effects use. Always false below API 31.
 * @property eventsUsingFallback the events that are not using their preferred Android effect on
 * this device, either because the constant is newer than the API level or because Android has no
 * equivalent at all.
 */
@Immutable
public data class HapticCapabilities(
    public val apiLevel: Int,
    public val hasVibrator: Boolean,
    public val hasAmplitudeControl: Boolean,
    public val primitivesSupported: Boolean,
    public val eventsUsingFallback: Set<TactileHaptic>,
) {
    /** True when every event maps to the effect Tactile would prefer on this device. */
    public val isFullySupported: Boolean
        get() = eventsUsingFallback.isEmpty()

    public companion object {
        /** The capabilities reported when haptics are unavailable, for example on a device with no vibrator. */
        public val Unavailable: HapticCapabilities = HapticCapabilities(
            apiLevel = 0,
            hasVibrator = false,
            hasAmplitudeControl = false,
            primitivesSupported = false,
            eventsUsingFallback = TactileHaptic.entries.toSet(),
        )
    }
}

/**
 * Where a haptic event goes.
 *
 * Implement this to route Tactile's haptics somewhere else, for example an in-app preference
 * recorder, a test double, or a game's own audio-haptic engine. The default implementation calls
 * [android.view.View.performHapticFeedback].
 */
public interface HapticSink {
    /** What this sink can do on this device. */
    public val capabilities: HapticCapabilities

    /**
     * Plays [type].
     *
     * @return true when the platform accepted the request. A false result is not an error: it
     * means the view was not attached, haptic feedback is switched off in the system settings, or
     * the device declined the effect.
     */
    public fun perform(type: TactileHaptic): Boolean
}

/**
 * Reads the constant and the fallback state for a [TactileHaptic] from [HapticPattern].
 *
 * This is an adapter, not a second table: [HapticPattern.forEvent] is the one description of what an
 * event plays, and everything that needs only the constant path goes through here.
 */
internal object HapticMapping {
    /** The constant used for [type] on a device running [apiLevel]. */
    internal fun constantFor(type: TactileHaptic, apiLevel: Int): Int =
        HapticPattern.forEvent(type, apiLevel).constant

    /**
     * Whether [type] is on a fallback on a device running [apiLevel]: either Android has no
     * equivalent, or the constant Tactile prefers is newer than the device.
     */
    internal fun isFallback(type: TactileHaptic, apiLevel: Int): Boolean =
        HapticPattern.forEvent(type, apiLevel).usesFallback

    /** Every event that is on a fallback at [apiLevel]. */
    internal fun fallbacks(apiLevel: Int): Set<TactileHaptic> =
        TactileHaptic.entries.filterTo(LinkedHashSet()) { isFallback(it, apiLevel) }
}
