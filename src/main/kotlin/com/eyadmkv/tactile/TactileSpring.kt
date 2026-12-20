package com.eyadmkv.tactile

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * A spring described the way Apple describes springs, plus the Compose spec it produces.
 *
 * Apple's `Spring` type is configured by a response (the perceptual duration of one oscillation,
 * in seconds) and a damping ratio (1.0 settles without overshooting, lower values bounce). Those
 * two numbers convert to a mass-spring system with unit mass:
 *
 * ```
 * stiffness = (2 * PI / response) ^ 2
 * damping   = 4 * PI * dampingRatio / response
 * ```
 *
 * Apple documents the conversion by worked example: `Spring(duration: 0.5, bounce: 0.3)` is
 * stiffness 157.9 and damping 17.6. [stiffness] and [damping] below reproduce those figures.
 *
 * [spec] hands the same two parameters to Compose's `spring(dampingRatio, stiffness)`, which uses
 * a unit mass too. The parameters are therefore equivalent to Apple's. The motion is not
 * bit-identical: Compose stops an animation when the remaining distance falls below a visibility
 * threshold (0.01 by default) instead of integrating Apple's settling model, so a Compose spring
 * can end slightly earlier than the equivalent Apple spring. See `docs/MOTION.md`.
 *
 * @property response the perceptual duration of one oscillation, in seconds. Must be greater than 0.
 * @property dampingRatio the damping ratio. 0 is undamped, 1 is critically damped, above 1 is
 * overdamped. Must be 0 or greater.
 */
@Immutable
public data class TactileSpring(
    public val response: Float,
    public val dampingRatio: Float,
) {
    init {
        require(response > 0f) { "response must be greater than 0, was $response" }
        require(dampingRatio >= 0f) { "dampingRatio must be 0 or greater, was $dampingRatio" }
    }

    /** The spring constant, with unit mass. */
    public val stiffness: Float
        get() {
            val omega = 2.0 * PI / response
            return (omega * omega).toFloat()
        }

    /** The damping coefficient, with unit mass. */
    public val damping: Float
        get() = (4.0 * PI * dampingRatio / response).toFloat()

    /**
     * Peak overshoot past the target, as a fraction of the distance travelled. 0 for critically
     * and over-damped springs.
     */
    public val overshoot: Float
        get() {
            if (dampingRatio >= 1f) return 0f
            val zeta = dampingRatio.toDouble()
            return exp(-zeta * PI / sqrt(1.0 - zeta * zeta)).toFloat()
        }

    /**
     * Estimated time in seconds until the motion stays within 1% of the target.
     *
     * An approximation of the analytic settling time for a unit-mass spring: `-ln(0.01) / (zeta * omega)`
     * for under-damped springs and `6.64 / omega` at critical damping. Apple's `settlingDuration`
     * uses its own epsilon and solver, so the two are close but not identical.
     */
    public val settlingDuration: Float
        get() {
            val omega = 2.0 * PI / response
            val seconds = if (dampingRatio < 1f) {
                -kotlin.math.ln(0.01) / (dampingRatio * omega)
            } else if (dampingRatio == 1f) {
                6.64 / omega
            } else {
                4.6 / (dampingRatio * omega)
            }
            return seconds.toFloat()
        }

    /** This spring as a Compose [SpringSpec] for [Float]. */
    public fun spec(): SpringSpec<Float> = spring(dampingRatio = dampingRatio, stiffness = stiffness)

    /**
     * This spring as a Compose [SpringSpec] for [T], with a visibility threshold for the type.
     *
     * @param visibilityThreshold the distance below which the animation is considered finished.
     */
    public fun <T> spec(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = dampingRatio, stiffness = stiffness, visibilityThreshold = visibilityThreshold)

    /** A copy of this spring with a different [response]. */
    public fun withResponse(response: Float): TactileSpring = copy(response = response)

    /** A copy of this spring with a different [dampingRatio]. */
    public fun withDampingRatio(dampingRatio: Float): TactileSpring = copy(dampingRatio = dampingRatio)

    /** The equivalent iOS 17 duration, which is the same number as [response]. */
    public val duration: Float get() = response

    /** The equivalent iOS 17 bounce, the inverse of [dampingRatio]. */
    public val bounce: Float
        get() = if (dampingRatio <= 1f) 1f - dampingRatio else 1f / dampingRatio - 1f

    /** The presets and the factories that build a spring from any of Apple's vocabularies. */
    public companion object {
        /**
         * Apple's `.smooth`: response 0.5s, damping ratio 1.0. Arrives without overshooting.
         *
         * Stiffness 157.9, damping 25.1, settles in about 0.53s. For neutral state changes where a
         * bounce would distract: layout changes, content swaps, a colour settling.
         */
        public val Smooth: TactileSpring = TactileSpring(response = 0.5f, dampingRatio = 1.0f)

        /**
         * Apple's `.snappy`: response 0.5s, damping ratio 0.85. Overshoots by 0.6%.
         *
         * Stiffness 157.9, damping 21.4, settles in about 0.43s. The default for presses and
         * toggles: fast enough to feel instant, with just enough give to read as physical.
         */
        public val Snappy: TactileSpring = TactileSpring(response = 0.5f, dampingRatio = 0.85f)

        /**
         * Apple's `.bouncy`: response 0.5s, damping ratio 0.7. Overshoots by 4.6%.
         *
         * Stiffness 157.9, damping 17.6, settles in about 0.52s. For arrival and confirmation:
         * a card entering, a favourite being saved.
         */
        public val Bouncy: TactileSpring = TactileSpring(response = 0.5f, dampingRatio = 0.7f)

        /**
         * Tactile's own, not Apple's: response 0.8s, damping ratio 1.0.
         *
         * Stiffness 61.7, damping 15.7, settles in about 0.85s. Gentle is the same damping as
         * [Smooth] with 2.5x less stiffness, so it takes longer and lands more softly. For large
         * surfaces that should not snap: sheets, full-screen panels, a page settling.
         */
        public val Soft: TactileSpring = TactileSpring(response = 0.8f, dampingRatio = 1.0f)

        /**
         * Tactile's own, not Apple's: response 0.55s, damping ratio 0.45. Overshoots by 20.5%.
         *
         * Stiffness 130.5, damping 10.3, settles in about 0.90s. Deliberately past the point Apple
         * warns about (WWDC23 calls a bounce above 0.4 too exaggerated for UI), so it is opt-in for
         * moments that should feel playful: a star tapped, a drag released with speed, a win.
         */
        public val Elastic: TactileSpring = TactileSpring(response = 0.55f, dampingRatio = 0.45f)

        /**
         * Apple's `.interactiveSpring`: response 0.15s, damping ratio 0.86.
         *
         * Stiffness 1754.6, damping 72.0, settles in about 0.13s. For motion that follows a
         * finger and must not lag it, and for the settle after a gesture is released.
         */
        public val Interactive: TactileSpring = TactileSpring(response = 0.15f, dampingRatio = 0.86f)

        /**
         * Builds a spring from Apple's `Spring(response:dampingRatio:)` vocabulary.
         *
         * @param response the perceptual duration of one oscillation, in seconds.
         * @param damping the damping ratio, 1.0 for no overshoot.
         */
        public fun of(response: Float, damping: Float): TactileSpring =
            TactileSpring(response = response, dampingRatio = damping)

        /**
         * Builds a spring from Apple's iOS 17 `Spring(duration:bounce:)` vocabulary.
         *
         * A bounce of 0 is critically damped, positive values overshoot, and negative values are
         * overdamped. The mapping is the one SwiftUI uses: `dampingRatio = 1 - bounce` for bounce
         * 0 or greater, and `dampingRatio = 1 / (1 + bounce)` below 0.
         *
         * @param duration the perceptual duration in seconds.
         * @param bounce the bounce, from -1 (exclusive) to 1.
         */
        public fun from(duration: Float, bounce: Float): TactileSpring {
            require(bounce > -1f && bounce <= 1f) { "bounce must be greater than -1 and at most 1, was $bounce" }
            val ratio = if (bounce >= 0f) 1f - bounce else 1f / (1f + bounce)
            return TactileSpring(response = duration, dampingRatio = ratio)
        }
    }
}
