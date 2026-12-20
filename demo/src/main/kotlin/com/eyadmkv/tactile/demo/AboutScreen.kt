package com.eyadmkv.tactile.demo

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.tactileClickable
import kotlinx.coroutines.delay

private const val DEPENDENCY = "implementation(\"com.github.eyadmkv:tactile:0.1.0\")"
private const val REPOSITORY = "github.com/eyadmkv/tactile"

@Composable
internal fun AboutScreen() {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.gutter)
            .padding(top = Space.l, bottom = Space.xxl + Space.l)
            .testTag("screen-about"),
    ) {
        Text("About", style = Type.display, color = palette.text)
        Spacer(Modifier.height(Space.s))
        Text(
            "Tactile is a Compose library for Apple's spring vocabulary, a haptic API that says " +
                "what each event means instead of which constant it picked, and the gestures that " +
                "otherwise get rebuilt in every app. It is not a widget set.",
            style = Type.body,
            color = palette.text,
        )

        Spacer(Modifier.height(Space.xl))
        MicroLabel("This build")
        Spacer(Modifier.height(Space.s))
        Frame {
            Column(Modifier.padding(horizontal = Space.m, vertical = Space.xs)) {
                KeyValueRow("Demo version", "0.1.0")
                Rule()
                KeyValueRow("Library", "0.1.0, not on JitPack yet")
                Rule()
                KeyValueRow("Minimum SDK", "24")
                Rule()
                KeyValueRow("License", "Apache 2.0")
                Rule()
                KeyValueRow("Compose", "foundation, ui, animation")
                Rule()
                KeyValueRow("Material", "demo only")
            }
        }

        Spacer(Modifier.height(Space.xl))
        MicroLabel("Install once 0.1.0 is tagged")
        Spacer(Modifier.height(Space.s))
        CopyLine(label = "Gradle", value = DEPENDENCY, tag = "copy-dependency")
        Spacer(Modifier.height(Space.s))
        CopyLine(label = "Repository", value = REPOSITORY, tag = "copy-repository")

        Spacer(Modifier.height(Space.xl))
        MicroLabel("How this app is wired")
        Spacer(Modifier.height(Space.s))
        Text(
            "Two values at the root of the composition: the motion policy and the haptics switch. " +
                "Everything below reads them.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.m))
        CodePanel(code = Snippets.setup, tag = "code-setup")

        Spacer(Modifier.height(Space.xl))
        Rule()
        Spacer(Modifier.height(Space.m))
        Text(
            "Spring parameters follow Apple's published documentation. The solver is Compose's, so " +
                "the motion matches the numbers, not the engine.",
            style = Type.small,
            color = palette.muted,
        )
        Spacer(Modifier.height(Space.s))
        Text(
            "Written by Eyad Mohammed. Not affiliated with Apple or Google.",
            style = Type.small,
            color = palette.muted,
        )
    }
}

@Composable
private fun CopyLine(label: String, value: String, tag: String) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = Space.m, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            MicroLabel(label)
            Spacer(Modifier.height(2.dp))
            Text(value, style = Type.mono, color = palette.text)
        }
        Spacer(Modifier.width(Space.m))
        Text(
            if (copied) "Copied" else "Copy",
            style = Type.micro,
            color = if (copied) palette.accentLine else palette.text,
            modifier = Modifier
                .testTag(tag)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, palette.hairline, RoundedCornerShape(8.dp))
                .tactileClickable(
                    onClick = {
                        context.getSystemService(ClipboardManager::class.java)
                            ?.setPrimaryClip(ClipData.newPlainText(label, value))
                        copied = true
                    },
                    pressScale = 0.95f,
                    haptic = TactileHaptic.ImpactLight,
                )
                .padding(horizontal = Space.m, vertical = Space.xs),
        )
    }
}
