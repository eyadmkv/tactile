package com.eyadmkv.tactile.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.tactileClickable

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TactileDemo() }
    }
}

private val screens = listOf("Motion", "Haptics", "Gestures", "Combos", "About")

@Composable
internal fun TactileDemo(startScreen: Int = 0, startDark: Boolean = true) {
    var screen by remember { mutableIntStateOf(startScreen) }
    var dark by remember { mutableStateOf(startDark) }
    var reduceMotion by remember { mutableStateOf(false) }
    var hapticsEnabled by remember { mutableStateOf(true) }
    val palette = if (dark) DarkPalette else LightPalette

    TactileSetup(hapticsEnabled = hapticsEnabled, reduceMotion = reduceMotion) {
        CompositionLocalProvider(LocalPalette provides palette) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(palette.background)
                    // The bar and the header sit inside the safe area, so a gesture bar, a
                    // three-button bar or a cutout can never sit on top of a screen's content.
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("root"),
            ) {
                Header(
                    dark = dark,
                    onToggleTheme = { dark = !dark },
                )
                Rule()
                // A gap above the bar, so a screen that scrolls ends clear of the rule instead of
                // butting into it.
                Box(Modifier.weight(1f).padding(bottom = Space.m)) {
                    when (screen) {
                        0 -> MotionLabScreen(reduceMotion = reduceMotion, onReduceMotion = { reduceMotion = it })
                        1 -> HapticsBenchScreen(hapticsEnabled = hapticsEnabled, onHapticsEnabled = { hapticsEnabled = it })
                        2 -> InteractionsScreen()
                        3 -> CombosScreen()
                        else -> AboutScreen()
                    }
                }
                Rule()
                NavBar(selected = screen, onSelect = { screen = it })
            }
        }
    }
}

@Composable
private fun Header(dark: Boolean, onToggleTheme: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.gutter, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(palette.accent),
        )
        Spacer(Modifier.width(Space.s))
        Text(
            "Tactile",
            style = Type.body.copy(fontWeight = FontWeight.SemiBold),
            color = palette.text,
        )
        Spacer(Modifier.width(Space.s))
        Text("0.1", style = Type.micro, color = palette.muted)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .border(1.dp, palette.hairline, RoundedCornerShape(999.dp))
                .tactileClickable(
                    onClick = onToggleTheme,
                    pressScale = 0.95f,
                    haptic = TactileHaptic.Selection,
                )
                .padding(horizontal = Space.m, vertical = 6.dp)
                .testTag("theme"),
        ) {
            Text(
                if (dark) "Light" else "Dark",
                style = Type.micro,
                color = palette.text,
            )
        }
    }
}

@Composable
private fun NavBar(selected: Int, onSelect: (Int) -> Unit) {
    val palette = LocalPalette.current
    Row(Modifier.fillMaxWidth().background(palette.background)) {
        screens.forEachIndexed { index, label ->
            val active = index == selected
            Column(
                Modifier
                    .weight(1f)
                    .testTag("nav-$index")
                    .tactileClickable(
                        onClick = { onSelect(index) },
                        pressScale = null,
                        haptic = TactileHaptic.Selection,
                    )
                    .padding(vertical = Space.m),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .width(18.dp)
                        .height(2.dp)
                        .background(if (active) palette.accent else androidx.compose.ui.graphics.Color.Transparent),
                )
                Spacer(Modifier.height(Space.s))
                Text(
                    label,
                    style = Type.nav.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (active) palette.text else palette.muted,
                )
            }
        }
    }
}
