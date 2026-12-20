package com.eyadmkv.tactile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.motion.LocalTactileMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * Gives a scroll container the iOS rubber band: content keeps moving a little past the edge, with
 * resistance that grows the further it goes, and springs back when released.
 *
 * Apply it to the scroll container itself:
 *
 * ```
 * LazyColumn(Modifier.tactileOverscroll(), state = listState) { ... }
 * ```
 *
 * The band is drawn by translating the container, so it does not recompose the content, and it is
 * disabled when the user has motion reduced.
 *
 * This is implemented on nested scroll rather than as an [androidx.compose.foundation.OverscrollEffect]
 * because an effect has to be handed to the scroll container when it is created, which a modifier
 * cannot do for a `LazyColumn`. See docs/DECISIONS.md.
 *
 * @param spring the spring that pulls the content back.
 * @param maxStretch the furthest the content can be pulled before the resistance stops it.
 */
public fun Modifier.tactileOverscroll(
    spring: TactileSpring = TactileSpring.Bouncy,
    maxStretch: Dp = 160.dp,
): Modifier = composed {
    val density = LocalDensity.current
    val limit = with(density) { maxStretch.toPx() }
    val motion = LocalTactileMotion.current
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val connection = remember(limit, spring, motion.reduceMotion) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                val next = rubberBand(offset.value + available.y, limit)
                scope.launch { offset.snapTo(next) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset.value == 0f) return Velocity.Zero
                offset.animateTo(0f, if (motion.reduceMotion) snap() else spring.spec())
                return available
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (offset.value != 0f) {
                    offset.animateTo(0f, if (motion.reduceMotion) snap() else spring.spec())
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer { translationY = offset.value }
}

/**
 * iOS's rubber band: `f(x) = (1 - 1 / (|x| * c / d + 1)) * d`, with the usual 0.55 resistance.
 *
 * The first pixels move almost one to one, and the travel approaches [dimension] asymptotically, so
 * the content can never be pulled further than that no matter how hard it is dragged.
 *
 * @param offset how far past the edge the content has been dragged, in pixels.
 * @param dimension the travel at which the band is effectively stopped, in pixels.
 */
internal fun rubberBand(offset: Float, dimension: Float): Float {
    if (dimension <= 0f) return 0f
    val distance = abs(offset)
    val stretched = (1f - 1f / (distance * RESISTANCE / dimension + 1f)) * dimension
    return stretched * sign(offset)
}

private const val RESISTANCE = 0.55f
