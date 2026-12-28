package app.legenda.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

data class LgColors(
    val wall: Color,
    val surface: Color,
    val raised: Color,
    val ink: Color,
    val inkMuted: Color,
    val line: Color,
    val teal: Color,
    val tealEdge: Color,
    val onTeal: Color,
    val tealSoft: Color,
    val red: Color,
    val redEdge: Color,
    val onRed: Color,
    val redSoft: Color,
    val mustard: Color,
    val mustardEdge: Color,
    val onMustard: Color,
    val mustardSoft: Color,
    val isDark: Boolean,
)

data class LgType(
    val poster: TextStyle = TextStyle(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold),
    val title: TextStyle = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
    val heading: TextStyle = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    val body: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    val bodyStrong: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    val label: TextStyle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    val small: TextStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    val russianHero: TextStyle = TextStyle(fontFamily = FontFamily.Serif, fontSize = 36.sp, lineHeight = 42.sp),
    val russian: TextStyle = TextStyle(fontFamily = FontFamily.Serif, fontSize = 20.sp, lineHeight = 26.sp),
    val cursive: TextStyle = TextStyle(fontFamily = FontFamily.Cursive, fontSize = 24.sp, lineHeight = 30.sp),
)

data class LgSpace(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
)

data class LgShape(
    val small: Shape = RoundedCornerShape(8.dp),
    val medium: Shape = RoundedCornerShape(14.dp),
    val large: Shape = RoundedCornerShape(22.dp),
)

private val LightPalette = LgColors(
    wall = Color(0xFFF4EEE2),
    surface = Color(0xFFFFFBF3),
    raised = Color(0xFFFFFFFF),
    ink = Color(0xFF1E1B18),
    inkMuted = Color(0xFF6B6259),
    line = Color(0xFFD9CFBE),
    teal = Color(0xFF1F6F6A),
    tealEdge = Color(0xFF144F4B),
    onTeal = Color(0xFFFFFFFF),
    tealSoft = Color(0xFFD5E9E5),
    red = Color(0xFFB8412E),
    redEdge = Color(0xFF842A1D),
    onRed = Color(0xFFFFFFFF),
    redSoft = Color(0xFFF3D9D3),
    mustard = Color(0xFFD9A036),
    mustardEdge = Color(0xFF9C6F17),
    onMustard = Color(0xFF1E1B18),
    mustardSoft = Color(0xFFF5E7C4),
    isDark = false,
)

private val DarkPalette = LgColors(
    wall = Color(0xFF141816),
    surface = Color(0xFF1D2220),
    raised = Color(0xFF262D2A),
    ink = Color(0xFFF1EBDD),
    inkMuted = Color(0xFFA9A193),
    line = Color(0xFF3A413D),
    teal = Color(0xFF4FB3A9),
    tealEdge = Color(0xFF2C7A72),
    onTeal = Color(0xFF0F1A18),
    tealSoft = Color(0xFF21403C),
    red = Color(0xFFE0695A),
    redEdge = Color(0xFF9E3D31),
    onRed = Color(0xFF1D0E0B),
    redSoft = Color(0xFF4A2A25),
    mustard = Color(0xFFE8B94F),
    mustardEdge = Color(0xFFA9802A),
    onMustard = Color(0xFF1E1600),
    mustardSoft = Color(0xFF45391F),
    isDark = true,
)

val LocalLgColors = staticCompositionLocalOf { LightPalette }
val LocalLgType = staticCompositionLocalOf { LgType() }
val LocalShowStress = staticCompositionLocalOf { true }
val LocalReduceMotion = staticCompositionLocalOf { false }

object Lg {
    val colors: LgColors
        @Composable get() = LocalLgColors.current

    val type: LgType
        @Composable get() = LocalLgType.current

    val space: LgSpace = LgSpace()

    val shape: LgShape = LgShape()
}

/** Stage accent colours: teal, mustard, red, deep teal, ink. */
fun stageColor(stage: Int, dark: Boolean): Color {
    val palette = if (dark) DarkPalette else LightPalette
    return when (stage) {
        1 -> palette.teal
        2 -> palette.mustard
        3 -> palette.red
        4 -> palette.tealEdge
        else -> palette.ink
    }
}

@Composable
fun LegendaTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.teal,
            onPrimary = palette.onTeal,
            background = palette.wall,
            surface = palette.surface,
            onSurface = palette.ink,
        )
    } else {
        lightColorScheme(
            primary = palette.teal,
            onPrimary = palette.onTeal,
            background = palette.wall,
            surface = palette.surface,
            onSurface = palette.ink,
        )
    }
    CompositionLocalProvider(
        LocalLgColors provides palette,
        LocalLgType provides LgType(),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

