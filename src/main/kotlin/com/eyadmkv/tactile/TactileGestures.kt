package com.eyadmkv.tactile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.motion.LocalTactileMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Springs the element towards [targetOffset], carrying velocity across retargets.
 *
 * The offset is applied while drawing, so moving does not recompose the content.
 *
 * @param targetOffset the offset to settle on, in pixels.
 * @param spring the spring used to get there.
 */
public fun Modifier.springOffset(
    targetOffset: IntOffset,
    spring: TactileSpring = TactileSpring.Snappy,
): Modifier = composed {
    val reduceMotion = LocalTactileMotion.current.reduceMotion
    this then SpringOffsetElement(targetOffset, spring, reduceMotion)
}

private class SpringOffsetElement(
    private val targetOffset: IntOffset,
    private val spring: TactileSpring,
    private val reduceMotion: Boolean,
) : ModifierNodeElement<SpringOffsetNode>() {

    override fun create(): SpringOffsetNode = SpringOffsetNode(targetOffset, spring, reduceMotion)

    override fun update(node: SpringOffsetNode) {
        node.update(targetOffset, spring, reduceMotion)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpringOffsetElement) return false
        return targetOffset == other.targetOffset && spring == other.spring && reduceMotion == other.reduceMotion
    }

    override fun hashCode(): Int {
        var result = targetOffset.hashCode()
        result = 31 * result + spring.hashCode()
        result = 31 * result + reduceMotion.hashCode()
        return result
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "springOffset"
        properties["targetOffset"] = targetOffset
        properties["spring"] = spring
    }
}

private class SpringOffsetNode(
    targetOffset: IntOffset,
    spring: TactileSpring,
    reduceMotion: Boolean,
) : Modifier.Node(), DrawModifierNode {

    private val offset = Animatable(targetOffset, IntOffset.VectorConverter)
    private var spring = spring
    private var reduceMotion = reduceMotion
    private var targetOffset = targetOffset
    private var job: Job? = null

    override fun onAttach() {
        restart()
    }

    override fun onDetach() {
        job?.cancel()
        job = null
    }

    fun update(targetOffset: IntOffset, spring: TactileSpring, reduceMotion: Boolean) {
        val changed = this.targetOffset != targetOffset || this.spring != spring || this.reduceMotion != reduceMotion
        this.targetOffset = targetOffset
        this.spring = spring
        this.reduceMotion = reduceMotion
        if (changed) restart()
    }

    private fun restart() {
        job?.cancel()
        job = coroutineScope.launch {
            offset.animateTo(targetOffset, if (reduceMotion) snap() else spring.spec<IntOffset>(null))
        }
    }

    override fun ContentDrawScope.draw() {
        translate(offset.value.x.toFloat(), offset.value.y.toFloat()) {
            this@draw.drawContent()
        }
    }
}

/**
 * Where a swipe-to-dismiss row is, and whether it has been dismissed.
 *
 * Hold it with [rememberTactileSwipeState] so it survives recomposition.
 */
@Stable
public class TactileSwipeState internal constructor() {
    internal val offset = Animatable(0f)
    internal var containerWidth by mutableIntStateOf(0)
    internal var dismissed by mutableStateOf(false)

    /** True once the row has been dismissed, by gesture or by the accessibility action. */
    public val isDismissed: Boolean
        get() = dismissed

    /** Dismisses the row without a gesture, which is what the accessibility action does. */
    public fun dismiss() {
        dismissed = true
    }
}

/** Remembers a [TactileSwipeState]. */
@Composable
public fun rememberTactileSwipeState(): TactileSwipeState = remember { TactileSwipeState() }

/**
 * Drags a row horizontally and dismisses it when the drag passes [threshold] or ends with enough
 * speed.
 *
 * TalkBack users never need the gesture: the row exposes a "Dismiss" accessibility action, and a
 * haptic marks the threshold so the gesture has a felt landmark as well as a visible one.
 *
 * @param state the holder for the row's offset and dismissal.
 * @param onDismiss called once when the row is dismissed.
 * @param threshold the fraction of the row's width the drag must cross. Velocity can dismiss below
 * it.
 * @param spring the spring used to settle back when the drag does not dismiss.
 * @param dismissHaptic the event played when the threshold is crossed.
 */
public fun Modifier.tactileSwipeToDismiss(
    state: TactileSwipeState? = null,
    onDismiss: () -> Unit,
    threshold: Float = 0.4f,
    spring: TactileSpring = TactileSpring.Bouncy,
    dismissHaptic: TactileHaptic = TactileHaptic.Tick,
): Modifier = composed {
    val swipe = state ?: rememberTactileSwipeState()
    val scope = rememberCoroutineScope()
    val haptics = LocalTactileHaptics.current
    val motion = LocalTactileMotion.current
    var crossed by remember { mutableStateOf(false) }

    LaunchedEffect(swipe) {
        snapshotFlowOfDismissal(swipe).collect { dismissed ->
            if (dismissed) onDismiss()
        }
    }

    val dragState = rememberDraggableState { delta ->
        scope.launch { swipe.offset.snapTo(swipe.offset.value + delta) }
        val limit = swipe.containerWidth * threshold
        val nowCrossed = limit > 0f && abs(swipe.offset.value) >= limit
        if (nowCrossed && !crossed) haptics.perform(dismissHaptic)
        crossed = nowCrossed
    }

    this
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction(label = "Dismiss") {
                    swipe.dismiss()
                    true
                },
            )
        }
        .draggable(
            state = dragState,
            orientation = Orientation.Horizontal,
            onDragStopped = { velocity ->
                val limit = swipe.containerWidth * threshold
                if (abs(swipe.offset.value) >= limit || abs(velocity) > 800f) {
                    swipe.dismiss()
                } else {
                    scope.launch {
                        swipe.offset.animateTo(
                            targetValue = 0f,
                            animationSpec = if (motion.reduceMotion) snap() else spring.spec(),
                        )
                    }
                }
            },
        )
        .graphicsLayer {
            swipe.containerWidth = size.width.toInt()
            translationX = swipe.offset.value
            val travel = size.width.coerceAtLeast(1f)
            alpha = 1f - (abs(swipe.offset.value) / (travel * 2f)).coerceIn(0f, 0.6f)
        }
}

private fun snapshotFlowOfDismissal(state: TactileSwipeState) =
    androidx.compose.runtime.snapshotFlow { state.isDismissed }
