package com.eyadmkv.tactile.demo

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The three colours the app is built from. Coral is the only accent in either theme. */
internal object Palette {
    val NearBlack = Color(0xFF0F1115)
    val Cream = Color(0xFFF4F1EA)
    val Coral = Color(0xFFFF5A4E)

    /**
     * Coral as a line or as text on the cream background. #FF5A4E on #F4F1EA measures 2.7:1, which
     * is under the 3:1 floor for a graphic and well under 4.5:1 for text. This is the same hue one
     * step darker: 4.7:1 on cream.
     */
    val CoralDeep = Color(0xFFC4392C)
}

/**
 * The colours for one theme.
 *
 * [accent] is a fill and always carries [onAccent] on top of it. [accentLine] is the same accent for
 * a stroke, a chart line or a label, and is the step that measures at least 4.5:1 against
 * [background].
 */
@Immutable
internal data class DemoPalette(
    val dark: Boolean,
    val background: Color,
    val surface: Color,
    val raised: Color,
    val text: Color,
    val muted: Color,
    val hairline: Color,
    val accent: Color,
    val onAccent: Color,
    val accentLine: Color,
)

internal val DarkPalette = DemoPalette(
    dark = true,
    background = Palette.NearBlack,
    surface = Color(0xFF161A20),
    raised = Color(0xFF1D2229),
    text = Palette.Cream,
    muted = Color(0xFFA6A199),
    hairline = Color(0xFF2A2E36),
    accent = Palette.Coral,
    onAccent = Palette.NearBlack,
    accentLine = Palette.Coral,
)

internal val LightPalette = DemoPalette(
    dark = false,
    background = Palette.Cream,
    surface = Color(0xFFEAE5DA),
    raised = Color(0xFFE0DACB),
    text = Palette.NearBlack,
    muted = Color(0xFF5E5A52),
    hairline = Color(0xFFD3CCBC),
    accent = Palette.Coral,
    onAccent = Palette.NearBlack,
    accentLine = Palette.CoralDeep,
)

internal val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** The type scale. Two families: the system sans for reading, monospace for numbers and code. */
internal object Type {
    val display = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    )
    val title = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    )
    val body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    )
    val small = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
    )
    val micro = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    )
    val mono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    )
    val nav = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    )
    val code = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 18.sp,
    )
}

/** The spacing scale. Every gap in the app is one of these. */
internal object Space {
    val hair = 1.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 20.dp
    val xl = 28.dp
    val xxl = 40.dp
    val gutter = 24.dp
}
