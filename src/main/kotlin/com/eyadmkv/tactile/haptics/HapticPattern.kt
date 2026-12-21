package com.eyadmkv.tactile.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Immutable

/**
 * One step of a [HapticPattern]: how strong the feedback is, how crisp it feels, and how long it
 * lasts.
 *
 * Android's haptic primitives are transients with a character of their own, so a step is a
 * description rather than a waveform. The composed effect plays each step at the offset the earlier
 * steps add up to, and a step's own length is the gap before the next one starts.
 *
 * @property durationMillis how long this step lasts, in milliseconds. Must be greater than zero.
 * @property intensity how strong the step is, from 0 to 1. It becomes the scale passed to the
 * platform primitive, so 0 is the quietest the device can play rather than silence.
 * @property sharpness how crisp the step is, from 0 to 1. High values read as a click, the middle
 * as a tick, low values as a thud. This is the same axis iOS calls sharpness; Tactile borrows the
 * idea, not the engine.
 */
@Immutable
public data class HapticStep(
    public val durationMillis: Int,
    public val intensity: Float,
    public val sharpness: Float = DEFAULT_SHARPNESS,
) {
    init {
        require(durationMillis > 0) {
            "durationMillis must be greater than 0, was $durationMillis"
        }
        require(intensity in 0f..1f) {
            "intensity must be between 0 and 1, was $intensity"
        }
        require(sharpness in 0f..1f) {
            "sharpness must be between 0 and 1, was $sharpness"
        }
    }

    public companion object {
        /** Neither crisp nor dull: the character of Android's tick primitive. */
        public const val DEFAULT_SHARPNESS: Float = 0.5f
    }
}

/**
 * What Tactile plays for one event on one device.
 *
 * Android gives an app two ways to play a haptic, and Tactile uses both. The default path is an
 * action-oriented [HapticFeedbackConstants] value performed through a view: no permission, the
 * system touch-feedback setting respected, and a fallback chosen by the platform when the device
 * has no matching effect. The opt-in path composes primitives for the events Android has no
 * constant for, which needs API 30 and the `VIBRATE` permission.
 *
 * A pattern describes both paths for one event at one API level, so there is one place that says
 * what an event is: [constant] is what the default path plays, and [steps] is what the composed
 * effect plays. Reading the pattern is how the demo's haptics bench explains a difference between
 * two phones.
 *
 * A pattern is a description, not a promise. The platform may substitute its own fallback for a
 * constant, and a device that does not support the primitives plays the constant instead. See
 * [HapticCapabilities] for what this device actually reports.
 *
 * @property steps the composed effect, in order. Empty when Tactile has no composed effect for this
 * event, in which case the constant is the whole of it.
 * @property constant the [HapticFeedbackConstants] value the default path performs.
 * @property usesFallback whether this event is on a fallback at this API level, either because
 * Android has no equivalent or because the constant Tactile prefers is newer than the device.
 */
@Immutable
public data class HapticPattern internal constructor(
    public val steps: List<HapticStep>,
    public val constant: Int,
    public val usesFallback: Boolean,
) {
    /** Whether Tactile has a composed effect for this event, rather than the constant alone. */
    public val hasCustomEffect: Boolean
        get() = steps.isNotEmpty()

    /** The length of the composed effect, in milliseconds. Zero when there is no composed effect. */
    public val totalDurationMillis: Int
        get() = steps.sumOf { it.durationMillis }

    public companion object {
        /** API 34 introduced the segment and toggle constants. */
        internal const val API_SEGMENT_TICKS: Int = 34

        /** API 30 introduced CONFIRM and REJECT. */
        internal const val API_CONFIRM_REJECT: Int = 30

        /** API 23 introduced CONTEXT_CLICK. */
        internal const val API_CONTEXT_CLICK: Int = 23

        /** The pattern for [event] on the device this is running on. */
        public fun forEvent(event: TactileHaptic): HapticPattern = forEvent(event, Build.VERSION.SDK_INT)

        /**
         * The pattern for [event] on a device running [apiLevel].
         *
         * @param apiLevel the device's `Build.VERSION.SDK_INT`.
         */
        public fun forEvent(event: TactileHaptic, apiLevel: Int): HapticPattern = HapticPattern(
            steps = stepsFor(event),
            constant = constantFor(event, apiLevel),
            usesFallback = isFallback(event, apiLevel),
        )

        /**
         * The composed effect for [event], or an empty list when the constant is the whole effect.
         *
         * Only the notification events have one. Android's constants already carry a character for
         * a key press, a context click and a long press, and replacing them with composed
         * primitives would be a second guess at what the platform already does well.
         */
        private fun stepsFor(event: TactileHaptic): List<HapticStep> = when (event) {
            // Two transients: a click, then a lighter tick 40 ms later, the shape Android uses for
            // a confirmation in its own apps.
            TactileHaptic.Success -> listOf(
                HapticStep(durationMillis = 40, intensity = 0.8f, sharpness = 0.9f),
                HapticStep(durationMillis = 40, intensity = 0.6f, sharpness = 0.6f),
            )

            // A dull thud with a tick after it: present, but not a failure.
            TactileHaptic.Warning -> listOf(
                HapticStep(durationMillis = 40, intensity = 0.7f, sharpness = 0.2f),
                HapticStep(durationMillis = 40, intensity = 0.5f, sharpness = 0.6f),
            )

            // Two thuds, the second softer, which reads as a double tap rather than a single buzz.
            TactileHaptic.Error -> listOf(
                HapticStep(durationMillis = 40, intensity = 1f, sharpness = 0.15f),
                HapticStep(durationMillis = 40, intensity = 0.8f, sharpness = 0.2f),
            )

            TactileHaptic.Selection,
            TactileHaptic.Tick,
            TactileHaptic.ImpactLight,
            TactileHaptic.ImpactMedium,
            TactileHaptic.ImpactHeavy,
            -> emptyList()
        }

        /**
         * The constant the default path performs for [event] at [apiLevel].
         *
         * Every value is a [HapticFeedbackConstants] member. The choices, and why:
         *
         * - Selection and Tick use the segment constants from API 34, and CLOCK_TICK below that.
         *   Both are deliberately subtle, because they are played repeatedly.
         * - Impact light, medium and heavy map to VIRTUAL_KEY, CONTEXT_CLICK and LONG_PRESS.
         *   Android has no impact vocabulary: these are key clicks, context clicks and long-press
         *   buzzes, in ascending weight.
         * - Success and Error use CONFIRM and REJECT from API 30, and fall back to CLOCK_TICK and
         *   LONG_PRESS below it.
         * - Warning has no Android equivalent at any level. CONTEXT_CLICK is used so that a warning
         *   is distinguishable from a success and an error, and LONG_PRESS below API 23.
         */
        private fun constantFor(event: TactileHaptic, apiLevel: Int): Int = when (event) {
            TactileHaptic.Selection ->
                if (apiLevel >= API_SEGMENT_TICKS) {
                    HapticFeedbackConstants.SEGMENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }

            TactileHaptic.Tick ->
                if (apiLevel >= API_SEGMENT_TICKS) {
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }

            TactileHaptic.ImpactLight -> HapticFeedbackConstants.VIRTUAL_KEY

            TactileHaptic.ImpactMedium ->
                if (apiLevel >= API_CONTEXT_CLICK) {
                    HapticFeedbackConstants.CONTEXT_CLICK
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }

            TactileHaptic.ImpactHeavy -> HapticFeedbackConstants.LONG_PRESS

            TactileHaptic.Success ->
                if (apiLevel >= API_CONFIRM_REJECT) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }

            TactileHaptic.Warning ->
                if (apiLevel >= API_CONTEXT_CLICK) {
                    HapticFeedbackConstants.CONTEXT_CLICK
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }

            TactileHaptic.Error ->
                if (apiLevel >= API_CONFIRM_REJECT) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
        }

        /**
         * Whether [event] is on a fallback at [apiLevel]: either Android has no equivalent, or the
         * constant Tactile prefers is newer than the device.
         */
        private fun isFallback(event: TactileHaptic, apiLevel: Int): Boolean = when (event) {
            TactileHaptic.Selection, TactileHaptic.Tick -> apiLevel < API_SEGMENT_TICKS
            TactileHaptic.ImpactLight, TactileHaptic.ImpactHeavy -> false
            TactileHaptic.ImpactMedium -> apiLevel < API_CONTEXT_CLICK
            TactileHaptic.Success, TactileHaptic.Error -> apiLevel < API_CONFIRM_REJECT
            TactileHaptic.Warning -> true
        }
    }
}
