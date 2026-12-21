package com.eyadmkv.tactile

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.unit.Constraints
import com.eyadmkv.tactile.haptics.NodeHaptics
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.motion.LocalTactileMotion
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val NextAnchorLabel: String = "Next position"
private const val PreviousAnchorLabel: String = "Previous position"

/**
 * Drags the element along [axis] between the anchors of [state], with a rubber band past the
 * first and last anchor. On release it springs to the nearest anchor with the release velocity.
 * A [TactileHaptic.Tick] fires each time the finger moves across an anchor.
 */
public fun Modifier.tactileDraggable(
    state: TactileDragState,
    spring: TactileSpring = TactileSpring.Interactive,
    axis: Orientation = Orientation.Vertical,
    enabled: Boolean = true,
): Modifier = this then TactileDraggableElement(state, spring, axis, enabled)

private class TactileDraggableElement(
    val state: TactileDragState,
    val spring: TactileSpring,
    val axis: Orientation,
    val enabled: Boolean,
) : ModifierNodeElement<TactileDraggableNode>() {
    override fun create(): TactileDraggableNode = TactileDraggableNode(state, spring, axis, enabled)

    override fun update(node: TactileDraggableNode) {
        node.update(state, spring, axis, enabled)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "tactileDraggable"
        properties["spring"] = spring
        properties["axis"] = axis
        properties["enabled"] = enabled
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TactileDraggableElement) return false
        return state == other.state &&
            spring == other.spring &&
            axis == other.axis &&
            enabled == other.enabled
    }

    override fun hashCode(): Int {
        var result = state.hashCode()
        result = 31 * result + spring.hashCode()
        result = 31 * result + axis.hashCode()
        result = 31 * result + enabled.hashCode()
        return result
    }
}

private class TactileDraggableNode(
    var state: TactileDragState,
    var spring: TactileSpring,
    var axis: Orientation,
    var enabled: Boolean,
) : DelegatingNode(),
    LayoutModifierNode,
    SemanticsModifierNode,
    CompositionLocalConsumerModifierNode {

    private val vertical: Boolean get() = axis == Orientation.Vertical
    private val velocityTracker = VelocityTracker()
    private val haptics = NodeHaptics()
    private var dragLock: Job? = null

    private val anchorActions: List<CustomAccessibilityAction> = listOf(
        CustomAccessibilityAction(NextAnchorLabel) { moveByAnchors(1) },
        CustomAccessibilityAction(PreviousAnchorLabel) { moveByAnchors(-1) },
    )

    private val layerBlock: GraphicsLayerScope.() -> Unit = {
        if (vertical) translationY = state.offset else translationX = state.offset
    }

    private val onSlopReached: (PointerInputChange, Float) -> Unit = { change, overSlop ->
        change.consume()
        beginDrag()
        velocityTracker.addPointerInputChange(change)
        dragBy(overSlop)
    }

    private val onDragChange: (PointerInputChange) -> Unit = { change ->
        velocityTracker.addPointerInputChange(change)
        val position = change.positionChange()
        dragBy(if (vertical) position.y else position.x)
        change.consume()
    }

    private val pointerInput = delegate(SuspendingPointerInputModifierNode { detectDrag() })

    fun update(state: TactileDragState, spring: TactileSpring, axis: Orientation, enabled: Boolean) {
        val layoutChanged = this.state !== state || this.axis != axis
        val enabledChanged = this.enabled != enabled
        this.state = state
        this.spring = spring
        this.axis = axis
        this.enabled = enabled
        state.spring = spring
        if (layoutChanged) invalidateMeasurement()
        if (enabledChanged) {
            invalidateSemantics()
            if (!enabled) {
                pointerInput.resetPointerInputHandler()
                cancelDrag()
            }
        }
    }

    override fun onAttach() {
        state.spring = spring
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        state.bind(density)
        state.extent = (if (vertical) placeable.height else placeable.width).toFloat()
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0, layerBlock = layerBlock)
        }
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        if (enabled) customActions = anchorActions
    }

    private suspend fun PointerInputScope.detectDrag() {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!enabled) return@awaitEachGesture
            val slop = if (vertical) {
                awaitVerticalTouchSlopOrCancellation(down.id, onSlopReached)
            } else {
                awaitHorizontalTouchSlopOrCancellation(down.id, onSlopReached)
            } ?: return@awaitEachGesture
            val completed = if (vertical) {
                verticalDrag(slop.id, onDragChange)
            } else {
                horizontalDrag(slop.id, onDragChange)
            }
            if (completed) {
                val velocity = velocityTracker.calculateVelocity()
                endDrag(if (vertical) velocity.y else velocity.x)
            } else {
                cancelDrag()
            }
        }
    }

    private fun beginDrag() {
        velocityTracker.resetTracking()
        state.reduceMotion = currentValueOf(LocalTactileMotion).reduceMotion
        state.rawOffset = state.rawFor(state.offset)
        dragLock?.cancel()
        // Undispatched so the lock is taken before the first offset write.
        dragLock = coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) { state.holdExclusive() }
    }

    private fun dragBy(delta: Float) {
        val previous = state.offset
        state.rawOffset += delta
        val next = state.displayFor(state.rawOffset)
        state.dragTo(next)
        val count = state.anchorCount
        for (i in 0 until count) {
            val anchor = state.anchorPx(i)
            val crossedUpward = previous < anchor && next >= anchor
            val crossedDownward = previous > anchor && next <= anchor
            if (crossedUpward || crossedDownward) {
                haptics.current(this).perform(TactileHaptic.Tick)
            }
        }
    }

    private fun endDrag(velocity: Float) {
        releaseLock()
        settle(state.nearestAnchor(state.offset), velocity)
    }

    private fun cancelDrag() {
        if (dragLock == null) return
        releaseLock()
        settle(state.nearestAnchor(state.offset), 0f)
    }

    private fun releaseLock() {
        dragLock?.cancel()
        dragLock = null
    }

    private fun settle(index: Int, velocity: Float) {
        state.reduceMotion = currentValueOf(LocalTactileMotion).reduceMotion
        coroutineScope.launch { state.settleToAnchor(index, velocity) }
    }

    private fun moveByAnchors(step: Int): Boolean {
        val target = state.currentAnchor + step
        if (!enabled || target < 0 || target >= state.anchorCount) return false
        settle(target, 0f)
        return true
    }
}
