package com.eyadmkv.tactile.motion

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.eyadmkv.tactile.TactileSpring

/**
 * How much motion the user has asked for.
 *
 * @property reduceMotion when true, Tactile applies state changes immediately instead of
 * animating them. It follows the system animator duration scale by default; an app can override it
 * through [LocalTactileMotion], for example with its own in-app setting.
 */
@Immutable
public data class TactileMotion(
    public val reduceMotion: Boolean,
) {
    public companion object {
        /** Motion allowed, which is the platform default. */
        public val Default: TactileMotion = TactileMotion(reduceMotion = false)

        /** Motion reduced to instant state changes. */
        public val Reduced: TactileMotion = TactileMotion(reduceMotion = true)
    }
}

/**
 * The motion policy for this part of the composition.
 *
 * Defaults to [TactileMotion.Default]. Provide [rememberTactileMotion] at the root of an app to
 * follow the system setting, or provide your own value to override it.
 */
public val LocalTactileMotion: ProvidableCompositionLocal<TactileMotion> =
    staticCompositionLocalOf { TactileMotion.Default }

/**
 * Returns whether the user has turned animations off for the system.
 *
 * Android expresses "reduce motion" as an animator duration scale of zero: the Accessibility
 * setting "Remove animations" and the developer option "Animator duration scale: off" both set it.
 * From API 26 [ValueAnimator.areAnimatorsEnabled] reports it directly; below that the scale is
 * read from [Settings.Global.ANIMATOR_DURATION_SCALE].
 *
 * @param context any context, used only to read the setting below API 26.
 */
public fun reduceMotionEnabled(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        return !ValueAnimator.areAnimatorsEnabled()
    }
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    return scale == 0f
}

/**
 * The motion policy for this part of the composition, read from the system setting unless
 * [reduceMotion] overrides it.
 *
 * @param reduceMotion an explicit override, or null to follow the system setting.
 */
@Composable
public fun rememberTactileMotion(reduceMotion: Boolean? = null): TactileMotion {
    val context = LocalContext.current
    val reduced = reduceMotion ?: reduceMotionEnabled(context)
    return remember(reduced) { TactileMotion(reduceMotion = reduced) }
}

/**
 * This spring as a Compose animation spec, honouring [LocalTactileMotion].
 *
 * With motion reduced the result is [snap], so a state change lands on the next frame instead of
 * travelling.
 */
@Composable
public fun TactileSpring.animatedSpec(): FiniteAnimationSpec<Float> =
    if (LocalTactileMotion.current.reduceMotion) snap() else spec()

/**
 * This spring as a Compose animation spec for [T], honouring [LocalTactileMotion].
 *
 * @param visibilityThreshold the distance below which the animation is considered finished.
 */
@Composable
public fun <T> TactileSpring.animatedSpec(visibilityThreshold: T?): FiniteAnimationSpec<T> =
    if (LocalTactileMotion.current.reduceMotion) snap() else spec(visibilityThreshold)
