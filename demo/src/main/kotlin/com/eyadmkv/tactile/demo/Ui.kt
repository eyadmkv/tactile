package com.eyadmkv.tactile.demo

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.TactileSpring
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.tactileClickable
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** A monospace label for a section, a field or a unit. */
@Composable
internal fun MicroLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalPalette.current.muted,
) {
    Text(text = text.uppercase(), style = Type.micro, color = color, modifier = modifier)
}

/** A one pixel rule, the only divider in the app. */
@Composable
internal fun Rule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalPalette.current.hairline))
}

/** A flat surface with a hairline border. No shadow, no elevation, no gradient. */
@Composable
internal fun Frame(
    modifier: Modifier = Modifier,
    background: Color = LocalPalette.current.surface,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .border(1.dp, LocalPalette.current.hairline, RoundedCornerShape(14.dp)),
        content = content,
    )
}

/** The heading of a section: a micro label, then the title, then the body. */
@Composable
internal fun Section(
    label: String,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    content: @Composable () -> Unit,
) {
    val palette = LocalPalette.current
    Column(modifier.fillMaxWidth()) {
        MicroLabel(label)
        Spacer(Modifier.height(Space.s))
        Text(title, style = Type.title, color = palette.text)
        if (body != null) {
            Spacer(Modifier.height(Space.xs))
            Text(body, style = Type.small, color = palette.muted)
        }
        Spacer(Modifier.height(Space.m))
        content()
    }
}

/** The primary and secondary buttons. Both are the same shape, only the fill differs. */
@Composable
internal fun DemoButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    haptic: TactileHaptic? = TactileHaptic.ImpactLight,
    tag: String? = null,
) {
    val palette = LocalPalette.current
    val fill = when {
        !enabled -> palette.surface
        primary -> palette.accent
        else -> Color.Transparent
    }
    val labelColor = when {
        !enabled -> palette.muted
        primary -> palette.onAccent
        else -> palette.text
    }
    Box(
        modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .border(
                1.dp,
                if (primary && enabled) palette.accent else palette.hairline,
                RoundedCornerShape(12.dp),
            )
            .tactileClickable(
                onClick = onClick,
                enabled = enabled,
                pressScale = if (enabled) 0.97f else null,
                spring = TactileSpring.Snappy,
                haptic = if (enabled) haptic else null,
            )
            .padding(horizontal = Space.l),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = Type.body.copy(fontWeight = FontWeight.Medium),
            color = labelColor,
            maxLines = 1,
        )
    }
}

/** A switch drawn from two boxes. It plays the selection haptic on change. */
@Composable
internal fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    tag: String? = null,
) {
    val palette = LocalPalette.current
    val haptics = LocalTactileHaptics.current
    val knob by animateFloatAsState(
        targetValue = if (checked) 20f else 2f,
        animationSpec = TactileSpring.Snappy.spec(),
        label = "knob",
    )
    Row(
        modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = {
                    haptics.perform(TactileHaptic.Selection)
                    onChange(it)
                },
            )
            .padding(vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = Type.body, color = palette.text)
            if (caption != null) {
                Spacer(Modifier.height(2.dp))
                Text(caption, style = Type.small, color = palette.muted)
            }
        }
        Spacer(Modifier.width(Space.m))
        Box(
            Modifier
                .size(width = 44.dp, height = 26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (checked) palette.accent else palette.raised)
                .border(1.dp, if (checked) palette.accent else palette.hairline, RoundedCornerShape(13.dp)),
        ) {
            Box(
                Modifier
                    .offset { IntOffset(knob.dp.roundToPx(), 0) }
                    .padding(vertical = 4.dp)
                    .size(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (checked) palette.onAccent else palette.muted),
            )
        }
    }
}

/** A label above a value, used for the derived spring numbers and the capability table. */
@Composable
internal fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Column(modifier.padding(vertical = Space.s)) {
        MicroLabel(label)
        Spacer(Modifier.height(2.dp))
        Text(value, style = Type.mono, color = palette.text)
    }
}

/** A label and a value on one line, separated by a rule. */
@Composable
internal fun KeyValueRow(label: String, value: String) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = Type.small, color = palette.muted, modifier = Modifier.weight(1f))
        Text(value, style = Type.mono, color = palette.text)
    }
}

/**
 * The Kotlin behind the example on this screen.
 *
 * The text comes from [Snippets], which is compiled in the demo and checked against this file by
 * [SnippetSourceTest]. A snippet that is not compiled cannot be shown here.
 */
@Composable
internal fun CodePanel(
    code: String,
    modifier: Modifier = Modifier,
    tag: String = "code-panel",
) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    var copied by remember(code) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }
    Column(modifier.fillMaxWidth().testTag(tag)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MicroLabel("Kotlin")
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, palette.hairline, RoundedCornerShape(8.dp))
                    .tactileClickable(
                        onClick = {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Tactile sample", code))
                            copied = true
                        },
                        pressScale = 0.95f,
                        haptic = TactileHaptic.ImpactLight,
                    )
                    .padding(horizontal = Space.m, vertical = Space.xs)
                    .testTag("copy"),
            ) {
                Text(
                    if (copied) "Copied" else "Copy",
                    style = Type.micro,
                    color = if (copied) palette.accentLine else palette.text,
                )
            }
        }
        Spacer(Modifier.height(Space.s))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surface)
                .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                .horizontalScroll(rememberScrollState())
                .padding(Space.m),
        ) {
            Column {
                code.lines().forEach { line ->
                    Text(
                        line,
                        style = Type.code,
                        color = if (line.trimStart().startsWith("//")) palette.muted else palette.text,
                    )
                }
            }
        }
    }
}
