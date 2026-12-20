package com.eyadmkv.tactile.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.haptics.rememberTactileHaptics
import com.eyadmkv.tactile.rememberTactileSwipeState
import com.eyadmkv.tactile.tactileSwipeToDismiss

@Composable
internal fun CombosScreen() {
    val palette = LocalPalette.current
    val haptics = rememberTactileHaptics()
    var saved by remember { mutableStateOf(false) }
    var segment by remember { mutableIntStateOf(0) }
    var shelved by remember { mutableIntStateOf(0) }
    var rowVisible by remember { mutableStateOf(true) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.gutter)
            .padding(top = Space.l, bottom = Space.xxl + Space.l)
            .testTag("screen-combos"),
    ) {
        Text("Combos", style = Type.display, color = palette.text)
        Spacer(Modifier.height(Space.s))
        Text(
            "The pieces together, in the shapes they get used in. Nothing here is a new API, " +
                "it is the library composed.",
            style = Type.small,
            color = palette.muted,
        )

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Save")
        Spacer(Modifier.height(Space.s))
        Text(
            "Elastic spring on the marker, selection on the way in, success on the way back.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.m))
        SaveToggle(saved = saved) { saved = !saved }

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Segmented")
        Spacer(Modifier.height(Space.s))
        Text(
            "One selection haptic per change, press scale on each segment.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.m))
        Segmented(labels = listOf("Day", "Week", "Month"), selected = segment) { segment = it }
        Spacer(Modifier.height(Space.s))
        Text(
            "showing ${listOf("today", "this week", "this month")[segment]}",
            style = Type.mono,
            color = palette.text,
        )

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Row action")
        Spacer(Modifier.height(Space.s))
        Text(
            "Swipe a row away, and a success haptic confirms it. The count is the receipt.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.m))
        if (rowVisible) {
            SwipeAwayRow(
                text = "Move to the archive",
                onDismiss = {
                    rowVisible = false
                    shelved++
                    haptics.perform(TactileHaptic.Success)
                },
            )
        } else {
            DemoButton(
                label = "Bring the row back",
                onClick = { rowVisible = true },
                tag = "restore-combo-row",
            )
        }
        Spacer(Modifier.height(Space.s))
        Text("$shelved archived", style = Type.mono, color = palette.text)

        Spacer(Modifier.height(Space.xl))
        CodePanel(code = Snippets.save, tag = "code-save")
        Spacer(Modifier.height(Space.l))
        CodePanel(code = Snippets.segmented, tag = "code-segmented")
    }
}

@Composable
private fun SwipeAwayRow(text: String, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .tactileSwipeToDismiss(
                state = rememberTactileSwipeState(),
                onDismiss = onDismiss,
                haptic = null,
            )
            .padding(horizontal = Space.m),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = Type.small, color = palette.text)
    }
}
