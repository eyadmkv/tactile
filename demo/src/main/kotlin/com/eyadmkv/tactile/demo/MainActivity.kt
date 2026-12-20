package com.eyadmkv.tactile.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eyadmkv.tactile.TactileSpring
import com.eyadmkv.tactile.pressScale
import com.eyadmkv.tactile.springOffset
import com.eyadmkv.tactile.tactileClickable
import com.eyadmkv.tactile.tactileDraggable
import com.eyadmkv.tactile.rememberTactileOverscrollEffect
import com.eyadmkv.tactile.rememberTactileSwipeState
import com.eyadmkv.tactile.tactileSwipeToDismiss
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.haptics.rememberTactileHaptics
import com.eyadmkv.tactile.motion.LocalTactileMotion
import com.eyadmkv.tactile.motion.TactileMotion
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.interaction.MutableInteractionSource
import kotlinx.coroutines.launch

private val Ink = Color(0xFF0F1115)
private val Cream = Color(0xFFF4F1EA)
private val Coral = Color(0xFFFF5A4E)
private val Surface = Color(0xFF16191F)
private val Hairline = Color(0x1FF4F1EA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalTactileMotion provides TactileMotion.Default) {
                Demo()
            }
        }
    }
}

@Composable
private fun Demo() {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(Ink)) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 8.dp)) {
            Text("Tactile", color = Cream, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = listOf("Motion lab", "Haptics bench", "Interactions")[tab],
                color = Cream.copy(alpha = 0.55f),
                fontSize = 14.sp,
            )
        }
        Tabs(tab) { tab = it }
        Box(Modifier.fillMaxSize()) {
            when (tab) {
                0 -> MotionLab()
                1 -> HapticsBench()
                else -> Interactions()
            }
        }
    }
}

@Composable
private fun Tabs(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("Motion", "Haptics", "Gestures").forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) Coral else Color.Transparent)
                    .border(1.dp, if (active) Coral else Hairline, RoundedCornerShape(999.dp))
                    .tactileClickable(onClick = { onSelect(index) }, haptic = TactileHaptic.Selection, pressScale = 0.97f)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(label, color = if (active) Ink else Cream, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun MotionLab() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Springs, measured", color = Cream, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Apple's presets are response 0.5s with a damping ratio of 1.0, 0.85 and 0.7.",
            color = Cream.copy(alpha = 0.6f),
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(20.dp))

        listOf(
            "Smooth" to TactileSpring.Smooth,
            "Snappy" to TactileSpring.Snappy,
            "Bouncy" to TactileSpring.Bouncy,
        ).forEach { (name, spring) -> SpringRow(name, spring) }

        Spacer(Modifier.height(24.dp))
        CustomSpring()
    }
}

@Composable
private fun SpringRow(name: String, spring: TactileSpring) {
    var run by remember { mutableIntStateOf(0) }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val travel = 220f

    Column(Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = Cream, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(90.dp))
            Text(
                "ζ ${"%.2f".format(spring.dampingRatio)}   k ${"%.1f".format(spring.stiffness)}",
                color = Cream.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Surface)
                .tactileClickable(
                    onClick = {
                        run++
                        scope.launch {
                            offset.snapTo(0f)
                            offset.animateTo(travel, spring.spec())
                        }
                    },
                    haptic = TactileHaptic.ImpactLight,
                    pressScale = null,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .padding(start = 10.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Coral)
                    .springOffset(IntOffset(offset.value.toInt(), 0), spring = spring),
            )
        }
    }
}

@Composable
private fun CustomSpring() {
    var response by remember { mutableStateOf(0.5f) }
    var damping by remember { mutableStateOf(0.8f) }
    var run by remember { mutableIntStateOf(0) }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val spring = TactileSpring.of(response, damping)

    Column {
        Text("Your own", color = Cream, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        Text("response ${"%.2f".format(response)}s", color = Cream.copy(alpha = 0.6f), fontSize = 12.sp)
        Slider(
            value = response,
            onValueChange = { response = it },
            valueRange = 0.1f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Coral,
                activeTrackColor = Coral,
                inactiveTrackColor = Cream.copy(alpha = 0.14f),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
        Text("damping ${"%.2f".format(damping)}", color = Cream.copy(alpha = 0.6f), fontSize = 12.sp)
        Slider(
            value = damping,
            onValueChange = { damping = it },
            valueRange = 0.1f..1.2f,
            colors = SliderDefaults.colors(
                thumbColor = Coral,
                activeTrackColor = Coral,
                inactiveTrackColor = Cream.copy(alpha = 0.14f),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
        Text(
            "stiffness ${"%.1f".format(spring.stiffness)}   damping coefficient ${"%.1f".format(spring.damping)}   overshoot ${"%.1f".format(spring.overshoot * 100)}%",
            color = Cream.copy(alpha = 0.55f),
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Surface)
                .tactileClickable(onClick = {
                    run++
                    scope.launch {
                        offset.snapTo(0f)
                        offset.animateTo(220f, spring.spec())
                    }
                }, haptic = TactileHaptic.ImpactMedium, pressScale = null),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .padding(start = 10.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Cream)
                    .springOffset(IntOffset(offset.value.toInt(), 0), spring = spring),
            )
        }
    }
}

@Composable
private fun HapticsBench() {
    val haptics = rememberTactileHaptics()
    val log = remember { mutableStateListOf<String>() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("What this device does", color = Cream, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        val capabilities = haptics.capabilities
        Text(
            buildString {
                append("API ").append(capabilities.apiLevel)
                append("\nvibrator ").append(capabilities.hasVibrator)
                append("\namplitude control ").append(capabilities.hasAmplitudeControl)
                append("\nprimitives ").append(capabilities.primitivesSupported)
                append("\nfallbacks ").append(
                    capabilities.eventsUsingFallback.joinToString { it.name }.ifEmpty { "none" },
                )
            },
            color = Cream.copy(alpha = 0.6f),
            fontSize = 13.sp,
            lineHeight = 22.sp,
        )
        Spacer(Modifier.height(20.dp))

        TactileHaptic.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { event ->
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(vertical = 5.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surface)
                            .tactileClickable(
                                onClick = {
                                    val played = haptics.perform(event)
                                    log.add(0, "${event.name}: ${if (played) "played" else "not played"}")
                                },
                                haptic = null,
                                pressScale = 0.97f,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(event.name, color = Cream, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        log.take(6).forEach { line ->
            Text(line, color = Cream.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Haptic feel cannot be recorded. These are the events, not what you feel.",
            color = Cream.copy(alpha = 0.45f),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun Interactions() {
    val rows = remember { mutableStateListOf("Archive the old draft", "Ship the release", "Reply to the review") }
    val dragState = com.eyadmkv.tactile.rememberTactileDragState(listOf(0.dp, 64.dp, 128.dp))
    val lastAnchor = "${dragState.currentAnchor * 64} dp"

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("Swipe, drag, scroll", color = Cream, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))

        Text("Swipe to dismiss", color = Cream.copy(alpha = 0.6f), fontSize = 12.sp)
        Column(Modifier.height(160.dp)) {
            rows.forEach { row ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Surface)
                        .tactileSwipeToDismiss(
                            state = rememberTactileSwipeState(),
                            onDismiss = { rows.remove(row) },
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(row, color = Cream, fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Drag, then release", color = Cream.copy(alpha = 0.6f), fontSize = 12.sp)
        Box(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Surface)
                .padding(12.dp),
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Coral)
                    .tactileDraggable(state = dragState),
            )
            Text(lastAnchor, color = Cream.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomEnd))
        }

        Spacer(Modifier.height(20.dp))
        Text("Rubber band", color = Cream.copy(alpha = 0.6f), fontSize = 12.sp)
        LazyColumn(
            Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(14.dp)),
            state = rememberLazyListState(),
            overscrollEffect = rememberTactileOverscrollEffect(),
        ) {
            items((1..8).toList()) { index ->
                Text(
                    "Row $index",
                    color = Cream,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Coral)
                .tactileClickable(onClick = { }, haptic = TactileHaptic.ImpactMedium)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Press me", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
