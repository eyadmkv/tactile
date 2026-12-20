package com.eyadmkv.tactile

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.awaitCancellation
import com.eyadmkv.tactile.motion.LocalTactileMotion
import kotlin.math.abs

internal const val ReducedMotionDurationMillis: Int = 120

/**
 * TactileSpring.spec() cannot see LocalTactileMotion because it is not composable, so each
 * component resolves the reduce-motion case itself: a short tween with no overshoot.
 */
internal fun motionAwareFloatSpec(spring: TactileSpring, reduceMotion: Boolean): AnimationSpec<Float> =
    if (reduceMotion) {
        tween(durationMillis = ReducedMotionDurationMillis, easing = FastOutSlowInEasing)
    } else {
        spring.spec<Float>()
    }

/**
 * State for [tactileSwipeToDismiss]. Horizontal offset is in pixels, positive towards the end.
 */
@Stable
public class TactileSwipeState {
    private val offsetState = mutableFloatStateOf(0f)
    private val dismissedState = mutableStateOf(false)
    private val mutex = MutatorMutex()

    internal var extent: Float = 0f
    internal var reduceMotion: Boolean = false

    /** Current horizontal displacement in pixels. */
    public val offset: Float get() = offsetState.floatValue

    /** Absolute displacement as a fraction of the element width, in 0..1. 0 until measured. */
    public val progress: Float
        get() {
            val width = extent
            return if (width > 0f) (abs(offset) / width).coerceIn(0f, 1f) else 0f
        }

    /** True once the dismiss animation has finished and before [reset] is called. */
    public val isDismissed: Boolean get() = dismissedState.value

    /** Brings a dismissed or displaced element back to rest and clears [isDismissed]. */
    public suspend fun reset() {
        exclusive {
            dismissedState.value = false
            animateOffsetTo(0f, 0f, motionAwareFloatSpec(TactileSpring.Smooth, reduceMotion))
        }
    }

    internal fun dragTo(value: Float) {
        offsetState.floatValue = value
    }

    internal fun markDismissed() {
        dismissedState.value = true
    }

    internal suspend fun animateOffsetTo(target: Float, velocity: Float, spec: AnimationSpec<Float>) {
        animate(
            initialValue = offset,
            targetValue = target,
            initialVelocity = velocity,
            animationSpec = spec,
        ) { value, _ -> offsetState.floatValue = value }
    }

    // Every writer uses the same priority, so the most recent animation always wins.
    internal suspend fun <R> exclusive(block: suspend () -> R): R =
        mutex.mutate(MutatePriority.UserInput, block)

    // Held for the duration of a finger drag so a running settle animation is cancelled.
    internal suspend fun holdExclusive() {
        exclusive { awaitCancellation() }
    }
}

@Composable
public fun rememberTactileSwipeState(): TactileSwipeState {
    val state = remember { TactileSwipeState() }
    val reduceMotion = LocalTactileMotion.current.reduceMotion
    SideEffect { state.reduceMotion = reduceMotion }
    return state
}
