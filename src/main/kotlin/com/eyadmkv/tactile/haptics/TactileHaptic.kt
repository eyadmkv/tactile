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
 * Maps a [TactileHaptic] onto Android's action-oriented haptic constants.
 *
 * Android's guidance is to use [android.view.HapticFeedbackConstants] through a `View` wherever an
 * action matches, because that path needs no permission, honours the system touch-feedback setting
 * and lets the platform substitute its own fallback. Where Android has no matching constant the
 * closest action is chosen and reported through [HapticCapabilities.eventsUsingFallback].
 */
internal object HapticMapping {
    /** API 34 introduced the segment and toggle constants. */
    internal const val API_SEGMENT_TICKS: Int = 34

    /** API 30 introduced CONFIRM and REJECT. */
    internal const val API_CONFIRM_REJECT: Int = 30

    /** API 23 introduced CONTEXT_CLICK. */
    internal const val API_CONTEXT_CLICK: Int = 23

    /**
     * The constant used for [type] on a device running [apiLevel].
     *
     * Every value is a [android.view.HapticFeedbackConstants] member. The choices, and why:
     *
     * - Selection and Tick use the segment constants from API 34, and CLOCK_TICK below that. Both
     *   are deliberately subtle, because they are played repeatedly.
     * - Impact light, medium and heavy map to VIRTUAL_KEY, CONTEXT_CLICK and LONG_PRESS. Android
     *   has no impact vocabulary: these are key clicks, context clicks and long-press buzzes, in
     *   ascending weight.
     * - Success and Error use CONFIRM and REJECT from API 30, and fall back to CLOCK_TICK and
     *   LONG_PRESS below it.
     * - Warning has no Android equivalent at any level. CONTEXT_CLICK is used so that a warning is
     *   distinguishable from a success and an error, and LONG_PRESS below API 23.
     */
    internal fun constantFor(type: TactileHaptic, apiLevel: Int): Int = when (type) {
        TactileHaptic.Selection ->
            if (apiLevel >= API_SEGMENT_TICKS) {
                android.view.HapticFeedbackConstants.SEGMENT_TICK
            } else {
                android.view.HapticFeedbackConstants.CLOCK_TICK
            }

        TactileHaptic.Tick ->
            if (apiLevel >= API_SEGMENT_TICKS) {
                android.view.HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            } else {
                android.view.HapticFeedbackConstants.CLOCK_TICK
            }

        TactileHaptic.ImpactLight -> android.view.HapticFeedbackConstants.VIRTUAL_KEY

        TactileHaptic.ImpactMedium ->
            if (apiLevel >= API_CONTEXT_CLICK) {
                android.view.HapticFeedbackConstants.CONTEXT_CLICK
            } else {
                android.view.HapticFeedbackConstants.VIRTUAL_KEY
            }

        TactileHaptic.ImpactHeavy -> android.view.HapticFeedbackConstants.LONG_PRESS

        TactileHaptic.Success ->
            if (apiLevel >= API_CONFIRM_REJECT) {
                android.view.HapticFeedbackConstants.CONFIRM
            } else {
                android.view.HapticFeedbackConstants.CLOCK_TICK
            }

        TactileHaptic.Warning ->
            if (apiLevel >= API_CONTEXT_CLICK) {
                android.view.HapticFeedbackConstants.CONTEXT_CLICK
            } else {
                android.view.HapticFeedbackConstants.LONG_PRESS
            }

        TactileHaptic.Error ->
            if (apiLevel >= API_CONFIRM_REJECT) {
                android.view.HapticFeedbackConstants.REJECT
            } else {
                android.view.HapticFeedbackConstants.LONG_PRESS
            }
    }

    /**
     * Whether [type] is on a fallback on a device running [apiLevel]: either Android has no
     * equivalent, or the constant Tactile prefers is newer than the device.
     */
    internal fun isFallback(type: TactileHaptic, apiLevel: Int): Boolean = when (type) {
        TactileHaptic.Selection, TactileHaptic.Tick -> apiLevel < API_SEGMENT_TICKS
        TactileHaptic.ImpactLight, TactileHaptic.ImpactHeavy -> false
        TactileHaptic.ImpactMedium -> apiLevel < API_CONTEXT_CLICK
        TactileHaptic.Success, TactileHaptic.Error -> apiLevel < API_CONFIRM_REJECT
        TactileHaptic.Warning -> true
    }

    /** Every event that is on a fallback at [apiLevel]. */
    internal fun fallbacks(apiLevel: Int): Set<TactileHaptic> =
        TactileHaptic.entries.filterTo(LinkedHashSet()) { isFallback(it, apiLevel) }
}
