package com.eyadmkv.tactile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role
import com.eyadmkv.tactile.haptics.rememberCurrentTactileHaptics
import com.eyadmkv.tactile.haptics.TactileHaptic

/**
 * A clickable element with press feedback and a haptic.
 *
 * Built on the standard [clickable] modifier, so semantics, focus, keyboard activation and TalkBack
 * behaviour stay the platform's. The scale and the haptic are independently optional: pass null for
 * either to drop it.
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
    val haptics = rememberCurrentTactileHaptics()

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
