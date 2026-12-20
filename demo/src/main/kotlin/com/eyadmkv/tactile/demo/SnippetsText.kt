package com.eyadmkv.tactile.demo

// Generated from Snippets.kt by tools/extract_snippets.py. Do not edit by hand.
// SnippetSourceTest fails when this file and Snippets.kt disagree.

internal object Snippets {
    val capabilities: String = """
@Composable
internal fun CapabilityRows(capabilities: HapticCapabilities) {
    Column {
        KeyValueRow("API level", capabilities.apiLevel.toString())
        Rule()
        KeyValueRow("Vibrator", if (capabilities.hasVibrator) "present" else "none")
        Rule()
        KeyValueRow("Amplitude control", if (capabilities.hasAmplitudeControl) "yes" else "no")
        Rule()
        KeyValueRow("Haptic primitives", if (capabilities.primitivesSupported) "yes" else "no")
        Rule()
        KeyValueRow(
            "Events on a fallback",
            "${'$'}{capabilities.eventsUsingFallback.size} of ${'$'}{TactileHaptic.entries.size}",
        )
    }
}
""".trimIndent()

    val curve: String = """
// Displacement of a unit-mass spring at time t, where 1 is the target.
internal fun springDisplacement(spring: TactileSpring, seconds: Float): Float {
    val zeta = spring.dampingRatio.toDouble()
    val omega = 2.0 * PI / spring.response
    val t = seconds.toDouble()
    return when {
        zeta < 1.0 -> {
            val damped = omega * sqrt(1.0 - zeta * zeta)
            1.0 - exp(-zeta * omega * t) * (cos(damped * t) + zeta * omega / damped * sin(damped * t))
        }
        zeta == 1.0 -> 1.0 - exp(-omega * t) * (1.0 + omega * t)
        else -> {
            val over = omega * sqrt(zeta * zeta - 1.0)
            1.0 - exp(-zeta * omega * t) * (coshSafe(over * t) + zeta * omega / over * sinhSafe(over * t))
        }
    }.toFloat()
}

private fun coshSafe(x: Double): Double = (exp(x) + exp(-x)) / 2.0

private fun sinhSafe(x: Double): Double = (exp(x) - exp(-x)) / 2.0
""".trimIndent()

    val drag: String = """
@Composable
internal fun DragArea(onAnchor: (Int) -> Unit) {
    val palette = LocalPalette.current
    val state = rememberTactileDragState(listOf(0.dp, 64.dp, 128.dp))
    LaunchedEffect(state.currentAnchor) { onAnchor(state.currentAnchor) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .padding(Space.m),
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.accent)
                .tactileDraggable(state = state, spring = TactileSpring.Interactive),
        )
    }
}
""".trimIndent()

    val haptic: String = """
@Composable
internal fun HapticButton(
    event: TactileHaptic,
    haptics: TactileHaptics,
    fallback: Boolean,
    onResult: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSound: (() -> Unit)? = null,
) {
    val palette = LocalPalette.current
    Column(
        modifier
            .height(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .tactileClickable(
                onClick = {
                    val played = haptics.perform(event)
                    onSound?.invoke()
                    onResult(if (played) "fired" else if (fallback) "fallback, not played" else "not played")
                },
                pressScale = 0.97f,
                haptic = null,
            )
            .padding(horizontal = Space.m),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(event.name, style = Type.mono, color = palette.text)
        Text(
            if (fallback) "fallback" else "preferred constant",
            style = Type.micro,
            color = if (fallback) palette.accentLine else palette.muted,
        )
    }
}
""".trimIndent()

    val lane: String = """
@Composable
internal fun SpringLane(
    spring: TactileSpring,
    run: Int,
    travel: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val offset = remember { Animatable(0f) }
    val reduceMotion = LocalTactileMotion.current.reduceMotion
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        offset.snapTo(0f)
        if (reduceMotion) offset.snapTo(travel) else offset.animateTo(travel, spring.spec())
    }
    Box(modifier.offset { IntOffset(offset.value.roundToInt(), 0) }) { content() }
}
""".trimIndent()

    val overscroll: String = """
@Composable
internal fun RubberBandList() {
    val palette = LocalPalette.current
    LazyColumn(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface),
        overscrollEffect = rememberTactileOverscrollEffect(),
    ) {
        items((1..8).toList()) { index ->
            Text(
                "Row ${'$'}index",
                style = Type.small,
                color = palette.text,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = Space.m, vertical = Space.m),
            )
        }
    }
}
""".trimIndent()

    val press: String = """
@Composable
internal fun PressDemo(onClick: () -> Unit) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.accent)
            .tactileClickable(
                onClick = onClick,
                pressScale = 0.94f,
                spring = TactileSpring.Snappy,
                haptic = TactileHaptic.ImpactMedium,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text("Press and hold", style = Type.body, color = palette.onAccent)
    }
}
""".trimIndent()

    val save: String = """
@Composable
internal fun SaveToggle(saved: Boolean, onToggle: () -> Unit) {
    val palette = LocalPalette.current
    val scale by animateFloatAsState(
        targetValue = if (saved) 1f else 0.86f,
        animationSpec = TactileSpring.Elastic.spec(),
        label = "saved",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .tactileClickable(
                onClick = onToggle,
                pressScale = 0.98f,
                haptic = if (saved) TactileHaptic.Success else TactileHaptic.Selection,
            )
            .padding(Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size((34 * scale).dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (saved) palette.accent else palette.raised)
                .border(1.dp, if (saved) palette.accent else palette.hairline, RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(Space.m))
        Text(
            if (saved) "Saved to the shelf" else "Save to the shelf",
            style = Type.small,
            color = palette.text,
        )
    }
}
""".trimIndent()

    val segmented: String = """
@Composable
internal fun Segmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .padding(Space.xs),
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) palette.raised else palette.surface)
                    .tactileClickable(
                        onClick = { onSelect(index) },
                        pressScale = 0.97f,
                        haptic = TactileHaptic.Selection,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = Type.small,
                    color = if (active) palette.text else palette.muted,
                )
            }
        }
    }
}
""".trimIndent()

    val setup: String = """
@Composable
internal fun TactileSetup(
    hapticsEnabled: Boolean,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalTactileMotion provides if (reduceMotion) TactileMotion.Reduced else TactileMotion.Default,
        LocalTactileHapticsConfig provides TactileHapticsConfig(enabled = hapticsEnabled),
        content = content,
    )
}
""".trimIndent()

    val swipe: String = """
@Composable
internal fun DismissibleRow(text: String, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .tactileSwipeToDismiss(
                state = rememberTactileSwipeState(),
                onDismiss = onDismiss,
                threshold = 0.4f,
                haptic = TactileHaptic.ImpactLight,
            )
            .padding(horizontal = Space.m),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = Type.small, color = palette.text)
    }
}
""".trimIndent()

}
