package com.eyadmkv.tactile.demo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.TactileSpring
import com.eyadmkv.tactile.haptics.TactileHaptic

private const val HORIZON = 1.1f

@Composable
internal fun MotionLabScreen(reduceMotion: Boolean, onReduceMotion: (Boolean) -> Unit) {
    val palette = LocalPalette.current
    var run by remember { mutableIntStateOf(0) }
    var response by remember { mutableFloatStateOf(0.5f) }
    var damping by remember { mutableFloatStateOf(0.85f) }
    val custom = TactileSpring.of(response, damping)
    val presets = listOf(
        "Smooth" to TactileSpring.Smooth,
        "Snappy" to TactileSpring.Snappy,
        "Bouncy" to TactileSpring.Bouncy,
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.gutter)
            .padding(top = Space.l, bottom = Space.xxl + Space.l)
            .testTag("screen-motion"),
    ) {
        Text("Motion lab", style = Type.display, color = palette.text)
        Spacer(Modifier.height(Space.s))
        Text(
            "Apple's three presets are response 0.5 s with a damping ratio of 1.0, 0.85 and 0.7. " +
                "One trigger starts all three on the same frame, over the same distance.",
            style = Type.small,
            color = palette.muted,
        )

        Spacer(Modifier.height(Space.xl))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MicroLabel("Race")
            Spacer(Modifier.weight(1f))
            Text("${run} runs", style = Type.micro, color = palette.muted)
        }
        Spacer(Modifier.height(Space.m))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            DemoButton(
                label = "Race",
                onClick = { run++ },
                primary = true,
                haptic = TactileHaptic.ImpactMedium,
                modifier = Modifier.weight(1f),
                tag = "race",
            )
            DemoButton(
                label = "Reset",
                onClick = { run = 0 },
                modifier = Modifier.weight(1f),
                tag = "reset-race",
            )
        }
        Spacer(Modifier.height(Space.m))
        presets.forEach { (name, spring) ->
            Lane(name = name, spring = spring, run = run)
        }

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Curve")
        Spacer(Modifier.height(Space.xs))
        Text(
            "Displacement over time, the spring below in coral. The three presets share a " +
                "stiffness and differ only in damping, so their grey curves nearly coincide.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.m))
        SpringCurve(current = custom, reduceMotion = reduceMotion)
        Spacer(Modifier.height(Space.s))
        CurveLegend()

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Tune")
        Spacer(Modifier.height(Space.s))
        Text("Your own spring", style = Type.title, color = palette.text)
        Spacer(Modifier.height(Space.xs))
        Text(
            "Two numbers, the same two Apple takes. Stiffness and damping are derived from them.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.m))
        SliderRow(
            label = "response",
            value = response,
            range = 0.1f..1.0f,
            display = "${"%.2f".format(response)} s",
            onChange = { response = it },
        )
        SliderRow(
            label = "damping ratio",
            value = damping,
            range = 0.1f..1.2f,
            display = "ζ ${"%.2f".format(damping)}",
            onChange = { damping = it },
        )
        Spacer(Modifier.height(Space.m))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            StatCell("stiffness", "%.1f".format(custom.stiffness), Modifier.weight(1f))
            StatCell("damping", "%.1f".format(custom.damping), Modifier.weight(1f))
        }
        Rule()
        Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            StatCell("overshoot", "%.1f%%".format(custom.overshoot * 100f), Modifier.weight(1f))
            StatCell("settles in", "%.2f s".format(custom.settlingDuration), Modifier.weight(1f))
        }
        Spacer(Modifier.height(Space.m))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            DemoButton(
                label = "Apple 0.5 s, 0.3 bounce",
                onClick = {
                    response = 0.5f
                    damping = 0.7f
                },
                modifier = Modifier.weight(1f),
                tag = "apple",
            )
            DemoButton(
                label = "Reset",
                onClick = {
                    response = 0.5f
                    damping = 0.85f
                },
                modifier = Modifier.weight(1f),
                tag = "reset-tune",
            )
        }
        Spacer(Modifier.height(Space.m))
        Text(
            "Loaded: response ${"%.2f".format(response)} s, damping ${"%.2f".format(damping)}, " +
                "bounce ${"%.2f".format(custom.bounce)}.",
            style = Type.small,
            color = palette.muted,
        )

        Spacer(Modifier.height(Space.l))
        Rule()
        ToggleRow(
            label = "Reduce motion",
            checked = reduceMotion,
            onChange = onReduceMotion,
            caption = "Every spring on this screen lands on the next frame instead of travelling.",
            tag = "reduce-motion",
        )
        Rule()

        Spacer(Modifier.height(Space.xl))
        CodePanel(code = Snippets.lane, tag = "code-motion")
    }
}

@Composable
private fun Lane(name: String, spring: TactileSpring, run: Int) {
    val palette = LocalPalette.current
    Column(Modifier.padding(vertical = Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = Type.mono, color = palette.text, modifier = Modifier.width(64.dp))
            Text("ζ ${"%.2f".format(spring.dampingRatio)}", style = Type.micro, color = palette.muted)
            Spacer(Modifier.weight(1f))
            Text("k ${"%.1f".format(spring.stiffness)}", style = Type.micro, color = palette.muted)
            Spacer(Modifier.width(Space.m))
            Text("${"%.2f".format(spring.settlingDuration)} s", style = Type.micro, color = palette.muted)
        }
        Spacer(Modifier.height(Space.s))
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surface)
                .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                .padding(horizontal = Space.s),
            contentAlignment = Alignment.CenterStart,
        ) {
            val travel = with(LocalDensity.current) { (maxWidth - 32.dp).toPx() }
            SpringLane(spring = spring, run = run, travel = travel) {
                Box(Modifier.size(20.dp).clip(RoundedCornerShape(10.dp)).background(palette.accent))
            }
        }
    }
}

@Composable
private fun SpringCurve(current: TactileSpring, reduceMotion: Boolean) {
    val palette = LocalPalette.current
    val presets = listOf(TactileSpring.Smooth, TactileSpring.Snappy, TactileSpring.Bouncy)
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .padding(Space.m)
            .testTag("curve"),
    ) {
        val top = 6.dp.toPx()
        val bottom = size.height - 14.dp.toPx()
        fun y(value: Float): Float = bottom - (bottom - top) * value.coerceIn(-0.25f, 1.35f)

        drawLine(palette.hairline, Offset(0f, y(1f)), Offset(size.width, y(1f)), 1.dp.toPx(), pathEffect = dash)
        drawLine(palette.hairline, Offset(0f, y(0f)), Offset(size.width, y(0f)), 1.dp.toPx())
        drawLine(palette.hairline, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx())

        presets.forEach { spring ->
            curve(spring, palette.muted.copy(alpha = 0.45f), 1.4f, reduceMotion, ::y)
        }
        curve(current, palette.accentLine, 2.4f, reduceMotion, ::y)
    }
}

private fun DrawScope.curve(
    spring: TactileSpring,
    color: Color,
    width: Float,
    reduceMotion: Boolean,
    y: (Float) -> Float,
) {
    val steps = 180
    val path = Path()
    for (index in 0..steps) {
        val t = HORIZON * index / steps
        val value = when {
            !reduceMotion -> springDisplacement(spring, t)
            index == 0 -> 0f
            else -> 1f
        }
        val x = size.width * index / steps
        if (index == 0) path.moveTo(x, y(value)) else path.lineTo(x, y(value))
    }
    drawPath(path, color, style = Stroke(width = width.dp.toPx(), cap = StrokeCap.Round))
}

@Composable
private fun CurveLegend() {
    val palette = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        LegendMark(palette.muted.copy(alpha = 0.45f), "presets, ζ 1.00 to 0.70")
        LegendMark(palette.accentLine, "the spring you tuned")
    }
}

@Composable
private fun LegendMark(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 12.dp, height = 2.dp).background(color))
        Spacer(Modifier.width(Space.xs))
        Text(label, style = Type.micro, color = LocalPalette.current.muted)
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onChange: (Float) -> Unit,
) {
    val palette = LocalPalette.current
    Column(Modifier.padding(top = Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = Type.small, color = palette.text)
            Spacer(Modifier.weight(1f))
            Text(display, style = Type.mono, color = palette.text)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.hairline,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
}
