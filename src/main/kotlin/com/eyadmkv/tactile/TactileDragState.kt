package com.eyadmkv.tactile

import androidx.compose.animation.core.animate
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.awaitCancellation
import com.eyadmkv.tactile.motion.LocalTactileMotion
import kotlin.math.abs
import kotlin.math.max

/**
 * State for [tactileDraggable]. [anchors] are offsets from the element's laid out position and
 * must be strictly ascending. The element starts on anchor 0.
 */
@Stable
public class TactileDragState(anchors: List<Dp>) {
    public val anchors: List<Dp> = anchors.toList()

    init {
        require(this.anchors.isNotEmpty()) { "anchors must not be empty" }
        for (i in 1 until this.anchors.size) {
            require(this.anchors[i] > this.anchors[i - 1]) { "anchors must be strictly ascending" }
        }
    }

    private val offsetState = mutableFloatStateOf(0f)
    private val anchorState = mutableIntStateOf(0)
    private val anchorsPx = FloatArray(this.anchors.size)
    private var densityValue = Float.NaN
    private val mutex = MutatorMutex()

    internal var extent: Float = 0f
    internal var spring: TactileSpring = TactileSpring.Interactive
    internal var reduceMotion: Boolean = false

    // Unbounded finger position; offset is this value after the rubber band is applied.
    internal var rawOffset: Float = 0f

    init {
        bind(1f)
    }

    /** Index of the anchor the element is at or moving towards. */
    public val currentAnchor: Int get() = anchorState.intValue

    /** Displacement in pixels along the drag axis, relative to the laid out position. */
    public val offset: Float get() = offsetState.floatValue

    public suspend fun animateToAnchor(index: Int) {
        settleToAnchor(index, 0f)
    }

    internal val anchorCount: Int get() = anchorsPx.size

    internal fun anchorPx(index: Int): Float = anchorsPx[index]

    internal fun bind(density: Float) {
        if (density == densityValue) return
        densityValue = density
        for (i in anchorsPx.indices) anchorsPx[i] = anchors[i].value * density
        offsetState.floatValue = anchorsPx[anchorState.intValue]
    }

    internal fun dragTo(value: Float) {
        offsetState.floatValue = value
    }

    internal fun nearestAnchor(position: Float): Int {
        var best = 0
        var bestDistance = abs(position - anchorsPx[0])
        for (i in 1 until anchorsPx.size) {
            val distance = abs(position - anchorsPx[i])
            if (distance < bestDistance) {
                best = i
                bestDistance = distance
            }
        }
        return best
    }

    internal fun displayFor(raw: Float): Float {
        val first = anchorsPx[0]
        val last = anchorsPx[anchorsPx.size - 1]
        val dimension = max(extent, 1f)
        return when {
            raw < first -> first - iosRubberBand(first - raw, dimension)
            raw > last -> last + iosRubberBand(raw - last, dimension)
            else -> raw
        }
    }

    internal fun rawFor(display: Float): Float {
        val first = anchorsPx[0]
        val last = anchorsPx[anchorsPx.size - 1]
        val dimension = max(extent, 1f)
        return when {
            display < first -> first - iosRubberBandInverse(first - display, dimension)
            display > last -> last + iosRubberBandInverse(display - last, dimension)
            else -> display
        }
    }

    internal suspend fun settleToAnchor(index: Int, velocity: Float) {
        require(index in anchors.indices) { "index $index is outside 0..${anchors.size - 1}" }
        anchorState.intValue = index
        exclusive {
            animate(
                initialValue = offset,
                targetValue = anchorsPx[index],
                initialVelocity = velocity,
                animationSpec = motionAwareFloatSpec(spring, reduceMotion),
            ) { value, _ -> offsetState.floatValue = value }
        }
    }

    internal suspend fun <R> exclusive(block: suspend () -> R): R =
        mutex.mutate(MutatePriority.UserInput, block)

    internal suspend fun holdExclusive() {
        exclusive { awaitCancellation() }
    }
}

@Composable
public fun rememberTactileDragState(anchors: List<Dp>): TactileDragState {
    val density = LocalDensity.current.density
    val state = remember(anchors) { TactileDragState(anchors).also { it.bind(density) } }
    val reduceMotion = LocalTactileMotion.current.reduceMotion
    SideEffect {
        state.bind(density)
        state.reduceMotion = reduceMotion
    }
    return state
}
