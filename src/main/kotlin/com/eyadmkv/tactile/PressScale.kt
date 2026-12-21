package com.eyadmkv.tactile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import com.eyadmkv.tactile.motion.LocalTactileMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Scales the element down while it is pressed and springs it back on release.
 *
 * Visual only: it does not handle clicks, so it can sit on any element that already has its own
 * click behaviour, including a Material button or a custom gesture. Pair it with
 * [tactileClickable] when the element has no click handling of its own.
 *
 * The scale is applied while drawing, so a press animates without recomposing the content.
 *
 * @param interactionSource the source that reports press interactions. Share it with the element's
 * click handling so one press drives both.
 * @param pressedScale the scale while pressed. 1 disables the effect.
 * @param spring the spring used for both directions.
 * @param enabled when false, presses do not scale.
 */
public fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
    spring: TactileSpring = TactileSpring.Snappy,
    enabled: Boolean = true,
): Modifier = composed {
    val reduceMotion = LocalTactileMotion.current.reduceMotion
    this then PressScaleElement(
        interactionSource = interactionSource,
        pressedScale = pressedScale,
        spring = spring,
        reduceMotion = reduceMotion,
        enabled = enabled,
    )
}

private class PressScaleElement(
    private val interactionSource: InteractionSource,
    private val pressedScale: Float,
    private val spring: TactileSpring,
    private val reduceMotion: Boolean,
    private val enabled: Boolean,
) : ModifierNodeElement<PressScaleNode>() {

    override fun create(): PressScaleNode = PressScaleNode(
        interactionSource = interactionSource,
        pressedScale = pressedScale,
        spring = spring,
        reduceMotion = reduceMotion,
        enabled = enabled,
    )

    override fun update(node: PressScaleNode) {
        node.update(interactionSource, pressedScale, spring, reduceMotion, enabled)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PressScaleElement) return false
        return interactionSource == other.interactionSource &&
            pressedScale == other.pressedScale &&
            spring == other.spring &&
            reduceMotion == other.reduceMotion &&
            enabled == other.enabled
    }

    override fun hashCode(): Int {
        var result = interactionSource.hashCode()
        result = 31 * result + pressedScale.hashCode()
        result = 31 * result + spring.hashCode()
        result = 31 * result + reduceMotion.hashCode()
        result = 31 * result + enabled.hashCode()
        return result
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "pressScale"
        properties["pressedScale"] = pressedScale
        properties["spring"] = spring
        properties["enabled"] = enabled
    }
}

private class PressScaleNode(
    private var interactionSource: InteractionSource,
    private var pressedScale: Float,
    private var spring: TactileSpring,
    private var reduceMotion: Boolean,
    private var enabled: Boolean,
) : Modifier.Node(),
    DrawModifierNode {

    private val scale = Animatable(1f)
    private var collection: Job? = null

    override fun onAttach() {
        restart()
    }

    override fun onDetach() {
        collection?.cancel()
        collection = null
    }

    fun update(
        interactionSource: InteractionSource,
        pressedScale: Float,
        spring: TactileSpring,
        reduceMotion: Boolean,
        enabled: Boolean,
    ) {
        val needsRestart = this.interactionSource !== interactionSource ||
            this.reduceMotion != reduceMotion ||
            this.enabled != enabled
        this.pressedScale = pressedScale
        this.spring = spring
        this.reduceMotion = reduceMotion
        this.enabled = enabled
        this.interactionSource = interactionSource
        if (needsRestart) restart()
    }

    private fun restart() {
        collection?.cancel()
        if (!enabled) {
            collection = coroutineScope.launch { scale.snapTo(1f) }
            return
        }
        collection = coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> animateTo(pressedScale)
                    is PressInteraction.Release, is PressInteraction.Cancel -> animateTo(1f)
                }
            }
        }
    }

    private suspend fun animateTo(target: Float) {
        scale.animateTo(target, if (reduceMotion) snap() else spring.spec())
    }

    override fun ContentDrawScope.draw() {
        val current = scale.value
        if (current == 1f) {
            drawContent()
        } else {
            withTransform({
                scale(current, current, Offset(size.width / 2f, size.height / 2f))
            }) {
                this@draw.drawContent()
            }
        }
    }
}
