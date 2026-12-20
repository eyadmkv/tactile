package com.eyadmkv.tactile.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.TactileHaptic

@Composable
internal fun InteractionsScreen() {
    val palette = LocalPalette.current
    val rows = remember { mutableStateListOf("Archive the old draft", "Ship the release", "Reply to the review") }
    var anchor by remember { mutableIntStateOf(0) }
    var presses by remember { mutableIntStateOf(0) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.gutter)
            .padding(top = Space.l, bottom = Space.xxl + Space.l)
            .testTag("screen-interactions"),
    ) {
        Text("Interactions", style = Type.display, color = palette.text)
        Spacer(Modifier.height(Space.s))
        Text(
            "The modifiers, each on its own, so the difference between them is visible. " +
                "Swipe and drag expose accessibility actions, so TalkBack never needs the gesture.",
            style = Type.small,
            color = palette.muted,
        )

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Press")
        Spacer(Modifier.height(Space.s))
        Text("Press scale on a Snappy spring, one light impact on the press.", style = Type.small, color = palette.muted)
        Spacer(Modifier.height(Space.m))
        PressDemo(onClick = { presses++ })
        Spacer(Modifier.height(Space.s))
        Text("$presses presses", style = Type.mono, color = palette.text)

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Swipe to dismiss")
        Spacer(Modifier.height(Space.s))
        Text(
            "40% of the width, or enough release velocity. The threshold crossing fires once.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.m))
        if (rows.isEmpty()) {
            Text("Every row is gone.", style = Type.small, color = palette.muted)
            Spacer(Modifier.height(Space.s))
            DemoButton(
                label = "Put the rows back",
                onClick = {
                    rows.clear()
                    rows.addAll(listOf("Archive the old draft", "Ship the release", "Reply to the review"))
                },
                tag = "restore-rows",
            )
        } else {
            rows.toList().forEach { row ->
                DismissibleRow(text = row, onDismiss = { rows.remove(row) })
                Spacer(Modifier.height(Space.s))
            }
        }

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Drag")
        Spacer(Modifier.height(Space.s))
        Row {
            Text(
                "Anchors at 0, 64 and 128 dp. A tick fires at each crossing.",
                style = Type.small,
                color = palette.muted,
            )
        }
        Spacer(Modifier.height(Space.m))
        DragArea(onAnchor = { anchor = it })
        Spacer(Modifier.height(Space.s))
        Text("anchor $anchor, ${anchor * 64} dp", style = Type.mono, color = palette.text)

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Rubber band")
        Spacer(Modifier.height(Space.s))
        Text(
            "Overscroll past the end of a list, with resistance that grows as it is pulled.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.m))
        RubberBandList()

        Spacer(Modifier.height(Space.xl))
        CodePanel(code = Snippets.press, tag = "code-press")
        Spacer(Modifier.height(Space.l))
        CodePanel(code = Snippets.swipe, tag = "code-swipe")
        Spacer(Modifier.height(Space.l))
        Text(
            "Drag and overscroll are in the same shape: remember the state or the effect, hand it to " +
                "the modifier or the container, and the library does the rest.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.width(0.dp))
    }
}
