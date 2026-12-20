package com.eyadmkv.tactile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.motion.LocalTactileMotion
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Springs the element towards [target], carrying velocity across retargets.
 *
 * The offset is applied while drawing, so moving does not recompose the content.
 *
 * @param target the offset to settle on, in pixels.
 * @param spring the spring used to get there.
 */
public fun Modifier.springOffset(
    target: IntOffset,
    spring: TactileSpring = TactileSpring.Snappy,
): Modifier = composed {
    val reduceMotion = LocalTactileMotion.current.reduceMotion
    this then SpringOffsetElement(target, spring, reduceMotion)
}

private class SpringOffsetElement(
    private val target: IntOffset,
    private val spring: TactileSpring,
    private val reduceMotion: Boolean,
) : ModifierNodeElement<SpringOffsetNode>() {

    override fun create(): SpringOffsetNode = SpringOffsetNode(target, spring, reduceMotion)

    override fun update(node: SpringOffsetNode) {
        node.update(target, spring, reduceMotion)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpringOffsetElement) return false
        return target == other.target && spring == other.spring && reduceMotion == other.reduceMotion
    }

    override fun hashCode(): Int {
        var result = target.hashCode()
        result = 31 * result + spring.hashCode()
        result = 31 * result + reduceMotion.hashCode()
        return result
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "springOffset"
        properties["target"] = target
        properties["spring"] = spring
    }
}

private class SpringOffsetNode(
    target: IntOffset,
    spring: TactileSpring,
    reduceMotion: Boolean,
) : Modifier.Node(), DrawModifierNode {

    private val offset = Animatable(target, IntOffset.VectorConverter)
    private var spring = spring
    private var reduceMotion = reduceMotion
    private var target = target
    private var job: Job? = null

    override fun onAttach() {
        restart()
    }

    override fun onDetach() {
        job?.cancel()
        job = null
    }

    fun update(target: IntOffset, spring: TactileSpring, reduceMotion: Boolean) {
        val changed = this.target != target || this.spring != spring || this.reduceMotion != reduceMotion
        this.target = target
        this.spring = spring
        this.reduceMotion = reduceMotion
        if (changed) restart()
    }

    private fun restart() {
        job?.cancel()
        job = coroutineScope.launch {
            offset.animateTo(target, if (reduceMotion) snap() else spring.spec<IntOffset>(null))
        }
    }

    override fun ContentDrawScope.draw() {
        translate(offset.value.x.toFloat(), offset.value.y.toFloat()) {
            this@draw.drawContent()
        }
    }
}

/**
 * Drags an element horizontally and removes it when the drag passes [threshold] or ends with
 * enough speed.
 *
 * TalkBack users never need the gesture: the element exposes a "Dismiss" accessibility action, and
 * a haptic marks the threshold so the gesture has a felt landmark as well as a visible one.
 *
 * @param onDismiss called once when the element is dismissed.
 * @param threshold the fraction of the element's width the drag must cross. Velocity can dismiss
 * below it.
 * @param spring the spring used to settle back when the drag does not dismiss.
 * @param dismissHaptic the event played when the threshold is crossed.
 */
public fun Modifier.tactileSwipeToDismiss(
    onDismiss: () -> Unit,
    threshold: Float = 0.4f,
    spring: TactileSpring = TactileSpring.Bouncy,
    dismissHaptic: TactileHaptic = TactileHaptic.Tick,
): Modifier = composed {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalTactileHaptics.current
    val motion = LocalTactileMotion.current
    var crossed by remember { mutableStateOf(false) }
    var containerWidth by remember { mutableIntStateOf(0) }

    val dragState = rememberDraggableState { delta ->
        scope.launch { offset.snapTo(offset.value + delta) }
        val limit = containerWidth * threshold
        val nowCrossed = limit > 0f && abs(offset.value) >= limit
        if (nowCrossed && !crossed) haptics.perform(dismissHaptic)
        crossed = nowCrossed
    }

    this
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction(label = "Dismiss") {
                    onDismiss()
                    true
                },
            )
        }
        .draggable(
            state = dragState,
            orientation = Orientation.Horizontal,
            onDragStopped = { velocity ->
                val limit = containerWidth * threshold
                if (abs(offset.value) >= limit || abs(velocity) > 800f) {
                    onDismiss()
                } else {
                    scope.launch {
                        offset.animateTo(
                            targetValue = 0f,
                            animationSpec = if (motion.reduceMotion) snap() else spring.spec(),
                        )
                    }
                }
            },
        )
        .graphicsLayer {
            containerWidth = size.width.toInt()
            translationX = offset.value
            val travel = size.width.coerceAtLeast(1f)
            alpha = 1f - (abs(offset.value) / (travel * 2f)).coerceIn(0f, 0.6f)
        }
}
