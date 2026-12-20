package com.eyadmkv.tactile.demo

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.haptics.rememberTactileHaptics

@Composable
internal fun HapticsBenchScreen(hapticsEnabled: Boolean, onHapticsEnabled: (Boolean) -> Unit) {
    val palette = LocalPalette.current
    val haptics = rememberTactileHaptics()
    val capabilities = haptics.capabilities
    var previewNoVibrator by remember { mutableStateOf(false) }
    var soundOn by remember { mutableStateOf(false) }
    val shown = if (previewNoVibrator) capabilities.copy(hasVibrator = false) else capabilities
    val log = remember { mutableStateListOf<String>() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.gutter)
            .padding(top = Space.l, bottom = Space.xxl + Space.l)
            .testTag("screen-haptics"),
    ) {
        Text("Haptics bench", style = Type.display, color = palette.text)
        Spacer(Modifier.height(Space.s))
        Text(
            "What this device reports, what each event resolves to here, and what the platform " +
                "answered when the event was played.",
            style = Type.small,
            color = palette.muted,
        )

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Capabilities")
        Spacer(Modifier.height(Space.s))
        Frame {
            Column(Modifier.padding(horizontal = Space.m, vertical = Space.xs)) {
                CapabilityRows(shown)
            }
        }

        Spacer(Modifier.height(Space.l))
        Rule()
        ToggleRow(
            label = "Haptics enabled",
            checked = hapticsEnabled,
            onChange = onHapticsEnabled,
            caption = "Off means no event reaches the platform. The log records the refusal.",
            tag = "haptics-enabled",
        )
        Rule()

        if (BuildConfig.DEBUG) {
            ToggleRow(
                label = "Play as sound",
                checked = soundOn,
                onChange = { soundOn = it },
                caption = "A tone standing in for each event, so the difference is audible without an " +
                    "actuator. It is an approximation of the weight and length, not the waveform.",
                tag = "sound",
            )
        }
        Spacer(Modifier.height(Space.m))
        DemoButton(
            label = if (previewNoVibrator) "Back to this device" else "Preview a device with no vibrator",
            onClick = { previewNoVibrator = !previewNoVibrator },
            tag = "preview-no-vibrator",
        )

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Events")
        Spacer(Modifier.height(Space.s))

        if (!shown.hasVibrator) {
            Frame(background = palette.raised) {
                Column(Modifier.padding(Space.m)) {
                    Text("No vibrator on this device", style = Type.title, color = palette.text)
                    Spacer(Modifier.height(Space.xs))
                    Text(
                        "The platform reports no vibrator, so none of these events can be felt here. " +
                            "The buttons are left out rather than offered as dead controls. On a phone " +
                            "the same screen shows one button per event.",
                        style = Type.small,
                        color = palette.muted,
                    )
                }
            }
        } else {
            TactileHaptic.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    pair.forEach { event ->
                        HapticButton(
                            event = event,
                            haptics = haptics,
                            fallback = event in capabilities.eventsUsingFallback,
                            onSound = if (soundOn) ({ HapticSound.play(event) }) else null,
                            onResult = { result ->
                                log.add(0, "${event.name}  $result")
                                if (log.size > 8) log.removeAt(log.size - 1)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(Space.s))
            }
        }

        Spacer(Modifier.height(Space.l))
        Row {
            MicroLabel("Log")
            Spacer(Modifier.weight(1f))
            Text("${log.size} of the last 8", style = Type.micro, color = palette.muted)
        }
        Spacer(Modifier.height(Space.s))
        Frame {
            Column(Modifier.padding(horizontal = Space.m, vertical = Space.xs)) {
                if (log.isEmpty()) {
                    Text(
                        "Nothing fired yet.",
                        style = Type.mono,
                        color = palette.muted,
                        modifier = Modifier.padding(vertical = Space.s),
                    )
                } else {
                    log.forEachIndexed { index, line ->
                        if (index > 0) Rule()
                        Text(
                            line,
                            style = Type.mono,
                            color = palette.text,
                            modifier = Modifier.padding(vertical = Space.s).testTag("log-line"),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Space.m))
        Text(
            "Played means the platform accepted the request. It does not mean you felt it: haptic " +
                "feel depends on the actuator, and no recording carries it.",
            style = Type.small,
            color = palette.muted,
        )

        Spacer(Modifier.height(Space.xl))
        CodePanel(code = Snippets.haptic, tag = "code-haptics")
    }
}
