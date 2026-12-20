// OverscrollEffect, OverscrollFactory and LocalOverscrollFactory are not marked experimental in the
// foundation API reference at the time of writing, so no OptIn is used here. If the pinned foundation
// version reports otherwise, add @OptIn at the declarations below and record it in docs/DECISIONS.md.
//
// A Modifier cannot install an overscroll effect on the scrollable below it: the effect has to be
// handed to the scrollable, which happens through LocalOverscrollFactory or the overscrollEffect
// parameter of the scroll container. That is why this file exposes a factory and a provider rather
// than a bare Modifier.tactileOverscroll().

package com.eyadmkv.tactile

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.max
import com.eyadmkv.tactile.motion.LocalTactileMotion

private const val RubberBandCoefficient: Float = 0.55f

// Fraction of the unconsumed fling velocity that is turned into an outward bounce.
private const val FlingBounceScale: Float = 0.15f

/** Displacement for a pull of [distance] pixels past the edge of a container of size [dimension]. */
internal fun iosRubberBand(distance: Float, dimension: Float): Float {
    if (distance <= 0f) return 0f
    return (1f - 1f / (distance * RubberBandCoefficient / dimension + 1f)) * dimension
}

/** Pull distance that [iosRubberBand] maps to [displacement]. */
internal fun iosRubberBandInverse(displacement: Float, dimension: Float): Float {
    if (displacement <= 0f) return 0f
    val ratio = (displacement / dimension).coerceAtMost(0.999f)
    return dimension / RubberBandCoefficient * (1f / (1f - ratio) - 1f)
}

internal fun signedRubberBand(raw: Float, dimension: Float): Float =
    if (raw >= 0f) iosRubberBand(raw, dimension) else -iosRubberBand(-raw, dimension)

/** Provides an effect that rubber-bands the scroll container instead of using the platform effect. */
public val TactileOverscrollFactory: OverscrollFactory = TactileOverscrollFactoryImpl

private object TactileOverscrollFactoryImpl : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = TactileOverscrollEffect()
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = System.identityHashCode(this)
}

/**
 * Makes every scroll container inside [content] use [TactileOverscrollFactory], so lazy lists,
 * verticalScroll and horizontalScroll pick up the rubber-band effect without further wiring.
 */
@Composable
public fun ProvideTactileOverscroll(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalOverscrollFactory provides TactileOverscrollFactory, content = content)
}

/**
 * Creates and remembers an effect for a single scroll container. Passing it to the container's
 * overscrollEffect parameter is the whole contract: the container feeds it scroll and fling
 * events and renders it.
 *
 * Modifier.overscroll is only for a custom component built on scrollable or draggable, where
 * nothing else renders the effect. Applying it to LazyColumn or another built-in container
 * attaches the effect a second time.
 */
@Composable
public fun rememberTactileOverscrollEffect(): OverscrollEffect = remember { TactileOverscrollEffect() }

internal class TactileOverscrollEffect : OverscrollEffect {
    private val rawX = mutableFloatStateOf(0f)
    private val rawY = mutableFloatStateOf(0f)
    private val offsetNode = TactileOverscrollNode(this)

    internal var width: Float = 1f
    internal var height: Float = 1f

    internal val pullX: Float get() = rawX.floatValue
    internal val pullY: Float get() = rawY.floatValue

    override val isInProgress: Boolean get() = rawX.floatValue != 0f || rawY.floatValue != 0f

    override val node: DelegatableNode get() = offsetNode

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        val unwound = Offset(unwind(rawX, delta.x), unwind(rawY, delta.y))
        val remaining = delta - unwound
        val scrolled = performScroll(remaining)
        val unconsumed = remaining - scrolled
        if (source != NestedScrollSource.UserInput) return unwound + scrolled
        rawX.floatValue += unconsumed.x
        rawY.floatValue += unconsumed.y
        return unwound + scrolled + unconsumed
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        val consumed = performFling(velocity)
        val remaining = velocity - consumed
        if (!isInProgress && remaining == Velocity.Zero) return
        val reduceMotion = offsetNode.isAttached &&
            offsetNode.currentValueOf(LocalTactileMotion).reduceMotion
        animate(
            typeConverter = Offset.VectorConverter,
            initialValue = Offset(rawX.floatValue, rawY.floatValue),
            targetValue = Offset.Zero,
            initialVelocity = Offset(remaining.x * FlingBounceScale, remaining.y * FlingBounceScale),
            animationSpec = offsetSpec(reduceMotion),
        ) { value, _ ->
            rawX.floatValue = value.x
            rawY.floatValue = value.y
        }
    }

    // Opposing movement first shrinks an existing overscroll before the content scrolls again.
    private fun unwind(raw: MutableFloatState, delta: Float): Float {
        val current = raw.floatValue
        if (current == 0f || delta == 0f || (current > 0f) == (delta > 0f)) return 0f
        val next = current + delta
        return if (next != 0f && (next > 0f) == (current > 0f)) {
            raw.floatValue = next
            delta
        } else {
            raw.floatValue = 0f
            -current
        }
    }

    private fun offsetSpec(reduceMotion: Boolean): AnimationSpec<Offset> =
        if (reduceMotion) {
            tween(durationMillis = ReducedMotionDurationMillis, easing = FastOutSlowInEasing)
        } else {
            TactileSpring.Smooth.spec<Offset>()
        }
}

private class TactileOverscrollNode(
    private val effect: TactileOverscrollEffect,
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private val layerBlock: GraphicsLayerScope.() -> Unit = {
        translationX = signedRubberBand(effect.pullX, effect.width)
        translationY = signedRubberBand(effect.pullY, effect.height)
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        effect.width = max(placeable.width, 1).toFloat()
        effect.height = max(placeable.height, 1).toFloat()
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0, layerBlock = layerBlock)
        }
    }
}
