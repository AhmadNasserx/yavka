package app.legenda.core.design

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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

data class LgSpace(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val gutter: Dp = 20.dp,
)

data class LgShape(
    val small: Shape = RoundedCornerShape(4.dp),
    val medium: Shape = RoundedCornerShape(6.dp),
    val large: Shape = RoundedCornerShape(6.dp),
)

private val LightPalette = LgColors(
    wall = Color(0xFFE6EEE7),
    surface = Color(0xFFF6FAF5),
    raised = Color(0xFFFFFFFF),
    ink = Color(0xFF14201E),
    inkMuted = Color(0xFF50605B),
    line = Color(0xFFC3D0C8),
    teal = Color(0xFF1D6B66),
    tealEdge = Color(0xFF114541),
    onTeal = Color(0xFFFFFFFF),
    tealSoft = Color(0xFFCFE5E0),
    red = Color(0xFFC93A22),
    redEdge = Color(0xFF862212),
    onRed = Color(0xFFFFFFFF),
    redSoft = Color(0xFFF8DAD2),
    mustard = Color(0xFFEDB024),
    mustardEdge = Color(0xFFA87608),
    onMustard = Color(0xFF14201E),
    mustardSoft = Color(0xFFFAE9BF),
    isDark = false,
)

private val DarkPalette = LgColors(
    wall = Color(0xFF0E1918),
    surface = Color(0xFF162523),
    raised = Color(0xFF1E312E),
    ink = Color(0xFFE8F0EB),
    inkMuted = Color(0xFFA2B4AE),
    line = Color(0xFF2D423E),
    teal = Color(0xFF55B8AE),
    tealEdge = Color(0xFF2F7C75),
    onTeal = Color(0xFF07201D),
    tealSoft = Color(0xFF1C3F3B),
    red = Color(0xFFF2705A),
    redEdge = Color(0xFFA83F2C),
    onRed = Color(0xFF2A0A04),
    redSoft = Color(0xFF47231C),
    mustard = Color(0xFFF3C250),
    mustardEdge = Color(0xFFA67C1D),
    onMustard = Color(0xFF1F1604),
    mustardSoft = Color(0xFF43361A),
    isDark = true,
)

private val StageLight = listOf(
    Color(0xFFC93A22),
    Color(0xFFD9990F),
    Color(0xFF1D6B66),
    Color(0xFF2A5D9C),
    Color(0xFF7B3A5C),
)

private val StageDark = listOf(
    Color(0xFFF2705A),
    Color(0xFFF3C250),
    Color(0xFF55B8AE),
    Color(0xFF7FB0E6),
    Color(0xFFD08DAF),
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

/** Stage line colour for stages 1 to 5, values outside that range clamp to the nearest stage. */
fun stageColor(stage: Int, dark: Boolean): Color {
    val palette = if (dark) StageDark else StageLight
    return palette[stage.coerceIn(1, palette.size) - 1]
}

@Composable
fun LegendaTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    val type = remember { LgType() }
    val scheme = remember(palette) { palette.materialScheme() }
    val typography = remember(type) { type.materialTypography() }
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(
        LocalLgColors provides palette,
        LocalLgType provides type,
        LocalReduceMotion provides reduceMotion,
        LocalContentColor provides palette.ink,
        LocalTextStyle provides type.body,
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = palette.teal,
            backgroundColor = palette.tealSoft,
        ),
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

private fun LgColors.materialScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = teal,
        onPrimary = onTeal,
        primaryContainer = tealSoft,
        onPrimaryContainer = tealEdge,
        inversePrimary = teal,
        secondary = tealEdge,
        onSecondary = onTeal,
        secondaryContainer = line,
        onSecondaryContainer = ink,
        tertiary = mustard,
        onTertiary = onMustard,
        tertiaryContainer = mustardSoft,
        onTertiaryContainer = ink,
        error = red,
        onError = onRed,
        errorContainer = redSoft,
        onErrorContainer = ink,
        background = wall,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = line,
        onSurfaceVariant = inkMuted,
        surfaceTint = teal,
        inverseSurface = ink,
        inverseOnSurface = wall,
        outline = inkMuted,
        outlineVariant = line,
        scrim = ink.copy(alpha = 0.4f),
        surfaceBright = raised,
        surfaceDim = wall,
        surfaceContainerLowest = wall,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = raised,
        surfaceContainerHighest = raised,
    )
}

private fun LgType.materialTypography(): Typography = Typography(
    headlineLarge = poster,
    headlineMedium = title,
    headlineSmall = title,
    titleLarge = heading,
    titleMedium = bodyStrong,
    titleSmall = label,
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = small,
    labelLarge = label,
    labelMedium = label,
    labelSmall = small,
)
