package com.eyadmkv.tactile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntOffset
import com.eyadmkv.tactile.motion.LocalTactileMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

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
