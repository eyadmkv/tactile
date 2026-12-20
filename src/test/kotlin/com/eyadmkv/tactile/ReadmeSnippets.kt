package com.eyadmkv.tactile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.LocalTactileHapticsConfig
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.haptics.TactileHapticsConfig
import com.eyadmkv.tactile.haptics.rememberTactileHaptics
import com.eyadmkv.tactile.motion.LocalTactileMotion
import com.eyadmkv.tactile.motion.TactileMotion

/**
 * Every code block in the README, written out so the compiler checks it.
 *
 * Nothing here runs. If a snippet in the README names a parameter, a default or a function that
 * the library does not have, this file stops compiling and the README is wrong.
 */
@Suppress("UNUSED_PARAMETER", "unused")
internal object ReadmeSnippets {

    // Quick start
    @Composable
    fun quickStart(open: () -> Unit) {
        Box(
            Modifier
                .size(120.dp)
                .tactileClickable(onClick = open),
        ) { }
    }

    // Root
    @Composable
    fun root(app: @Composable () -> Unit) {
        TactileRoot {
            app()
        }
    }

    // Using a spring
    @Composable
    fun usingASpring(pressed: Boolean) {
        val spring = TactileSpring.Bouncy
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.94f else 1f,
            animationSpec = spring.spec(),
            label = "scale",
        )
        Box(Modifier.size((120 * scale).dp))
    }

    // Custom springs
    fun customSprings() {
        val a = TactileSpring.of(response = 0.35f, damping = 0.8f)
        val b = TactileSpring.from(duration = 0.5f, bounce = 0.3f)
        check(a.response == 0.35f && b.bounce > 0f)
    }

    // Other types
    fun otherTypes() {
        val spring = TactileSpring.Snappy
        val offsetSpec = spring.spec<IntOffset>()
        val colorSpec = spring.spec<Color>()
        check(offsetSpec != colorSpec)
    }

    // Haptics
    @Composable
    fun haptics() {
        val haptics = rememberTactileHaptics()
        haptics.perform(TactileHaptic.Selection)
        haptics.perform(TactileHaptic.ImpactMedium)
        haptics.perform(TactileHaptic.Success)
        val capabilities = rememberTactileHaptics().capabilities
        check(capabilities.apiLevel > 0)
    }

    // Custom effects and the global switch
    @Composable
    fun configureHaptics(userPrefersHaptics: Boolean, content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalTactileHapticsConfig provides TactileHapticsConfig(
                enabled = userPrefersHaptics,
                useCustomEffects = false,
            ),
            content = content,
        )
    }

    // pressScale with your own clickable
    @Composable
    fun pressScale(open: () -> Unit) {
        val source = remember { MutableInteractionSource() }
        Box(
            Modifier
                .pressScale(
                    interactionSource = source,
                    pressedScale = 0.96f,
                    spring = TactileSpring.Snappy,
                )
                .clickable(interactionSource = source, indication = null) { open() },
        ) { }
    }

    // tactileClickable, every parameter
    @Composable
    fun tactileClickable(open: () -> Unit) {
        Box(
            Modifier.tactileClickable(
                onClick = open,
                enabled = true,
                onClickLabel = "Open item",
                role = Role.Button,
                pressScale = 0.96f,
                spring = TactileSpring.Snappy,
                haptic = TactileHaptic.ImpactLight,
            ),
        ) { }
    }

    // springOffset
    @Composable
    fun springOffset(offset: IntOffset) {
        Box(
            Modifier.springOffset(
                targetOffset = offset,
                spring = TactileSpring.Bouncy,
            ),
        ) { }
    }

    // tactileDraggable
    @Composable
    fun draggable() {
        Box(
            Modifier.tactileDraggable(
                state = rememberTactileDragState(anchors = listOf(0.dp, 120.dp)),
                spring = TactileSpring.Interactive,
            ),
        ) { }
    }

    // tactileSwipeToDismiss
    @Composable
    fun swipeToDismiss(archive: () -> Unit) {
        val swipeState = rememberTactileSwipeState()
        Box(
            Modifier.tactileSwipeToDismiss(
                state = swipeState,
                onDismiss = archive,
                threshold = 0.4f,
                dismissActionLabel = "Archive",
            ),
        ) { }
    }

    // Overscroll, one container
    @Composable
    fun overscrollOneContainer(content: @Composable () -> Unit) {
        val listState = rememberLazyListState()
        LazyColumn(
            overscrollEffect = rememberTactileOverscrollEffect(),
            state = listState,
        ) { }
    }

    // Overscroll, every container in a screen
    @Composable
    fun overscrollEveryContainer(app: @Composable () -> Unit) {
        ProvideTactileOverscroll { app() }
    }

    // Reduce motion override
    @Composable
    fun reduceMotionOverride(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalTactileMotion provides TactileMotion(reduceMotion = true),
            content = content,
        )
    }
}
