package com.eyadmkv.tactile

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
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
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.eyadmkv.tactile.motion.LocalTactileMotion
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.haptics.NodeHaptics

// A release faster than this dismisses even if the travel threshold was not reached.
private const val VelocityThresholdDpPerSecond: Float = 700f

/**
 * Lets the element be dragged horizontally and dismissed by travel or velocity.
 *
 * @param threshold fraction of the element width that must be travelled to dismiss, in (0, 1].
 * @param haptic fired when the threshold is first crossed during a drag and again on dismiss.
 * @param dismissActionLabel the label TalkBack reads for the dismiss action. Translate it with the
 * rest of the app's strings.
 */
public fun Modifier.tactileSwipeToDismiss(
    state: TactileSwipeState,
    onDismiss: () -> Unit,
    threshold: Float = 0.4f,
    enabled: Boolean = true,
    haptic: TactileHaptic? = TactileHaptic.ImpactLight,
    dismissActionLabel: String = "Dismiss",
): Modifier {
    require(threshold > 0f && threshold <= 1f) { "threshold must be in (0, 1], was $threshold" }
    return this then TactileSwipeToDismissElement(
        state = state,
        onDismiss = onDismiss,
        threshold = threshold,
        enabled = enabled,
        haptic = haptic,
        dismissActionLabel = dismissActionLabel,
    )
}

private class TactileSwipeToDismissElement(
    val state: TactileSwipeState,
    val onDismiss: () -> Unit,
    val threshold: Float,
    val enabled: Boolean,
    val haptic: TactileHaptic?,
    val dismissActionLabel: String,
) : ModifierNodeElement<TactileSwipeToDismissNode>() {
    override fun create(): TactileSwipeToDismissNode =
        TactileSwipeToDismissNode(state, onDismiss, threshold, enabled, haptic, dismissActionLabel)

    override fun update(node: TactileSwipeToDismissNode) {
        node.update(state, onDismiss, threshold, enabled, haptic, dismissActionLabel)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "tactileSwipeToDismiss"
        properties["threshold"] = threshold
        properties["enabled"] = enabled
        properties["haptic"] = haptic
        properties["dismissActionLabel"] = dismissActionLabel
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TactileSwipeToDismissElement) return false
        return state == other.state &&
            onDismiss == other.onDismiss &&
            threshold == other.threshold &&
            enabled == other.enabled &&
            haptic == other.haptic &&
            dismissActionLabel == other.dismissActionLabel
    }

    override fun hashCode(): Int {
        var result = state.hashCode()
        result = 31 * result + onDismiss.hashCode()
        result = 31 * result + threshold.hashCode()
        result = 31 * result + enabled.hashCode()
        result = 31 * result + (haptic?.hashCode() ?: 0)
        result = 31 * result + dismissActionLabel.hashCode()
        return result
    }
}

private class TactileSwipeToDismissNode(
    var state: TactileSwipeState,
    var onDismiss: () -> Unit,
    var threshold: Float,
    var enabled: Boolean,
    var haptic: TactileHaptic?,
    var dismissActionLabel: String,
) : DelegatingNode(),
    LayoutModifierNode,
    SemanticsModifierNode,
    CompositionLocalConsumerModifierNode {

    private val velocityTracker = VelocityTracker()
    private val haptics = NodeHaptics()
    private var pastThreshold = false
    private var dragLock: Job? = null

    private val dismissActions: List<CustomAccessibilityAction>
        get() = listOf(
            CustomAccessibilityAction(dismissActionLabel) {
                dismissFromAccessibility()
                true
            },
        )

    private val layerBlock: GraphicsLayerScope.() -> Unit = { translationX = state.offset }

    private val onSlopReached: (PointerInputChange, Float) -> Unit = { change, overSlop ->
        change.consume()
        beginDrag()
        velocityTracker.addPointerInputChange(change)
        dragBy(overSlop)
    }

    private val onDragChange: (PointerInputChange) -> Unit = { change ->
        velocityTracker.addPointerInputChange(change)
        dragBy(change.positionChange().x)
        change.consume()
    }

    private val pointerInput = delegate(SuspendingPointerInputModifierNode { detectSwipe() })

    fun update(
        state: TactileSwipeState,
        onDismiss: () -> Unit,
        threshold: Float,
        enabled: Boolean,
        haptic: TactileHaptic?,
        dismissActionLabel: String,
    ) {
        val stateChanged = this.state !== state
        val enabledChanged = this.enabled != enabled
        val labelChanged = this.dismissActionLabel != dismissActionLabel
        this.state = state
        this.onDismiss = onDismiss
        this.threshold = threshold
        this.enabled = enabled
        this.haptic = haptic
        this.dismissActionLabel = dismissActionLabel
        if (labelChanged) invalidateSemantics()
        if (stateChanged) invalidateMeasurement()
        if (enabledChanged) {
            invalidateSemantics()
            if (!enabled) {
                pointerInput.resetPointerInputHandler()
                cancelDrag()
            }
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        state.extent = placeable.width.toFloat()
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0, layerBlock = layerBlock)
        }
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        if (enabled && !state.isDismissed) customActions = dismissActions
    }

    private suspend fun PointerInputScope.detectSwipe() {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!enabled || state.isDismissed) return@awaitEachGesture
            val slop = awaitHorizontalTouchSlopOrCancellation(down.id, onSlopReached)
                ?: return@awaitEachGesture
            val completed = horizontalDrag(slop.id, onDragChange)
            if (completed) endDrag(velocityTracker.calculateVelocity().x) else cancelDrag()
        }
    }

    private fun beginDrag() {
        velocityTracker.resetTracking()
        state.reduceMotion = currentValueOf(LocalTactileMotion).reduceMotion
        dragLock?.cancel()
        // Undispatched so the lock is taken before the first offset write.
        dragLock = coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) { state.holdExclusive() }
        val extent = state.extent
        pastThreshold = extent > 0f && abs(state.offset) >= threshold * extent
    }

    private fun dragBy(delta: Float) {
        val extent = state.extent
        if (extent <= 0f) return
        val next = (state.offset + delta).coerceIn(-extent, extent)
        state.dragTo(next)
        val past = abs(next) >= threshold * extent
        if (past && !pastThreshold) fire(haptic)
        pastThreshold = past
    }

    private fun endDrag(velocity: Float) {
        releaseLock()
        val extent = state.extent
        val offset = state.offset
        val travelled = extent > 0f && abs(offset) >= threshold * extent
        val velocityLimit = requireDensity().density * VelocityThresholdDpPerSecond
        val flung = abs(velocity) >= velocityLimit && offset * velocity > 0f
        if (extent > 0f && (travelled || flung)) {
            commitDismiss(if (offset >= 0f) 1f else -1f, velocity)
        } else {
            settleBack(velocity)
        }
    }

    private fun cancelDrag() {
        if (dragLock == null) return
        releaseLock()
        settleBack(0f)
    }

    private fun releaseLock() {
        dragLock?.cancel()
        dragLock = null
    }

    private fun settleBack(velocity: Float) {
        val spec = motionAwareFloatSpec(TactileSpring.Snappy, currentValueOf(LocalTactileMotion).reduceMotion)
        coroutineScope.launch {
            state.exclusive { state.animateOffsetTo(0f, velocity, spec) }
        }
    }

    private fun commitDismiss(direction: Float, velocity: Float) {
        fire(haptic)
        val reduceMotion = currentValueOf(LocalTactileMotion).reduceMotion
        state.reduceMotion = reduceMotion
        val spec = motionAwareFloatSpec(TactileSpring.Snappy, reduceMotion)
        coroutineScope.launch {
            // If the user grabs the element mid-animation this throws and onDismiss is not called.
            state.exclusive {
                state.animateOffsetTo(direction * state.extent, velocity, spec)
                state.markDismissed()
            }
            onDismiss()
        }
    }

    private fun dismissFromAccessibility() {
        if (!enabled || state.isDismissed || state.extent <= 0f) return
        commitDismiss(1f, 0f)
    }

    private fun fire(event: TactileHaptic?) {
        if (event != null) haptics.current(this).perform(event)
    }
}
