package com.eyadmkv.tactile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.motion.LocalTactileMotion
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Where a draggable element sits, and which anchor it last settled on.
 *
 * Hold it with [rememberTactileDragState] so it survives recomposition. The element follows the
 * finger while it is dragged and springs to the nearest anchor on release, carrying the release
 * velocity so a flick carries past an anchor the finger never reached.
 *
 * @param anchors the positions the element can settle on, in dp from the start of the axis. Must
 * not be empty.
 */
@Stable
public class TactileDragState internal constructor(
    public val anchors: List<Dp>,
) {
    init {
        require(anchors.isNotEmpty()) { "anchors must not be empty" }
    }

    internal var density: Density? = null
    internal val offsetPx = Animatable(0f)

    /** The anchor the element last settled on, or is heading to. */
    public var currentAnchorIndex: Int by mutableIntStateOf(0)
        internal set

    /** The element's current position, in dp from the start of the axis. */
    public val offset: Dp
        get() = density?.let { with(it) { offsetPx.value.toDp() } } ?: anchors.first()

    /** The anchor the element last settled on. */
    public val currentAnchor: Dp
        get() = anchors[currentAnchorIndex.coerceIn(anchors.indices)]

    internal fun anchorPx(index: Int, density: Density): Float =
        with(density) { anchors[index.coerceIn(anchors.indices)].toPx() }

    /**
     * The anchor a release should land on, biasing towards the next one in the direction of
     * [velocityPxPerSecond] when the flick is fast enough.
     */
    internal fun anchorFor(velocityPxPerSecond: Float, density: Density): Int {
        if (abs(velocityPxPerSecond) > FLICK_VELOCITY) {
            val step = if (velocityPxPerSecond > 0) 1 else -1
            val fromCurrent = (currentAnchorIndex + step).coerceIn(anchors.indices)
            if (fromCurrent != currentAnchorIndex) return fromCurrent
        }
        var best = 0
        var bestDistance = Float.MAX_VALUE
        anchors.forEachIndexed { index, anchor ->
            val distance = abs(anchorPx(index, density) - offsetPx.value)
            if (distance < bestDistance) {
                bestDistance = distance
                best = index
            }
        }
        return best
    }

    private companion object {
        /** px per second above which a flick moves one anchor in its direction. */
        private const val FLICK_VELOCITY = 900f
    }
}

/** Remembers a [TactileDragState] for the given [anchors]. */
@Composable
public fun rememberTactileDragState(anchors: List<Dp> = listOf(0.dp)): TactileDragState =
    remember(anchors) { TactileDragState(anchors) }

/**
 * Drags the element along one axis and springs it to the nearest anchor on release.
 *
 * The release velocity is handed to the spring, so a flick continues past the finger. Crossing into
 * a new anchor plays a [com.eyadmkv.tactile.haptics.TactileHaptic.Tick], and a TalkBack user can
 * move between anchors with the "Next anchor" and "Previous anchor" accessibility actions.
 *
 * @param state the holder for the element's position.
 * @param spring the spring used to settle on release.
 * @param onAnchorChange called with the anchor the element settled on.
 */
public fun Modifier.tactileDraggable(
    state: TactileDragState,
    spring: TactileSpring = TactileSpring.Interactive,
    onAnchorChange: (Dp) -> Unit = {},
): Modifier = composed {
    val density = LocalDensity.current
    val haptics = LocalTactileHaptics.current
    val motion = LocalTactileMotion.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(state, density) {
        state.density = density
        state.offsetPx.snapTo(state.anchorPx(state.currentAnchorIndex, density))
    }

    fun settle(index: Int) {
        state.currentAnchorIndex = index
        scope.launch {
            state.offsetPx.animateTo(
                targetValue = state.anchorPx(index, density),
                animationSpec = if (motion.reduceMotion) snap() else spring.spec(),
            )
        }
        onAnchorChange(state.anchors[index])
    }

    val dragState = rememberDraggableState { delta ->
        scope.launch {
            state.offsetPx.snapTo(state.offsetPx.value + delta)
            val nearest = state.anchorFor(0f, density)
            if (nearest != state.currentAnchorIndex) {
                state.currentAnchorIndex = nearest
                haptics.tick()
            }
        }
    }

    this
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction(label = "Next anchor") {
                    settle((state.currentAnchorIndex + 1).coerceAtMost(state.anchors.lastIndex))
                    true
                },
                CustomAccessibilityAction(label = "Previous anchor") {
                    settle((state.currentAnchorIndex - 1).coerceAtLeast(0))
                    true
                },
            )
        }
        .draggable(
            state = dragState,
            orientation = Orientation.Vertical,
            onDragStopped = { velocity -> settle(state.anchorFor(velocity, density)) },
        )
        .graphicsLayer {
            translationY = state.offsetPx.value
        }
}
