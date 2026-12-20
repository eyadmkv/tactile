package com.eyadmkv.tactile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.motion.LocalTactileMotion

/**
 * Scales the element down while it is pressed and springs it back on release.
 *
 * Visual only: it does not handle clicks, so it can sit on any element that already has its own
 * click behaviour, including a Material button or a custom gesture. Pair it with
 * [tactileClickable] when the element has no click handling of its own.
 *
 * The scale is written inside a graphics layer, so a press animates without recomposing the
 * content.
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
    val scale = remember { Animatable(1f) }
    val motion = LocalTactileMotion.current

    LaunchedEffect(interactionSource, pressedScale, spring, enabled, motion.reduceMotion) {
        if (!enabled) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        val spec = if (motion.reduceMotion) null else spring.spec()
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> scale.animateTo(pressedScale, spec ?: snap())
                is PressInteraction.Release, is PressInteraction.Cancel -> scale.animateTo(1f, spec ?: snap())
            }
        }
    }

    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * A clickable element with press feedback and a haptic.
 *
 * Built on the standard [clickable] modifier, so semantics, focus, keyboard activation, ripples and
 * TalkBack behaviour are the platform's. The scale and the haptic are independently optional: pass
 * `null` for either to drop it.
 *
 * @param onClick invoked once per click, through the standard click handling.
 * @param enabled whether the element accepts clicks.
 * @param onClickLabel the label TalkBack reads for the click action, for example "Open settings".
 * @param role the element's role, for example [Role.Button].
 * @param interactionSource an optional source to share with [pressScale], so both react to one press.
 * @param pressScale the pressed scale, or null to disable the scale.
 * @param spring the spring used by the scale.
 * @param haptic the event played when the press begins, or null for no haptic.
 */
public fun Modifier.tactileClickable(
    onClick: () -> Unit,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    pressScale: Float? = 0.96f,
    spring: TactileSpring = TactileSpring.Snappy,
    haptic: TactileHaptic? = TactileHaptic.ImpactLight,
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalTactileHaptics.current

    LaunchedEffect(source, haptic, enabled) {
        if (!enabled || haptic == null) return@LaunchedEffect
        source.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) haptics.perform(haptic)
        }
    }

    var modifier: Modifier = this
    if (pressScale != null) {
        modifier = modifier.pressScale(
            interactionSource = source,
            pressedScale = pressScale,
            spring = spring,
            enabled = enabled,
        )
    }
    modifier.clickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        interactionSource = source,
        indication = null,
        onClick = onClick,
    )
}
