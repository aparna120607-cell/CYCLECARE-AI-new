package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = DeepPlum,
    onPrimary = PureWellnessWhite,
    primaryContainer = SoftLavenderContainer,
    onPrimaryContainer = DeepPlum,
    secondary = BlushPink,
    onSecondary = PureWellnessWhite,
    secondaryContainer = BlushPinkSoft,
    onSecondaryContainer = DeepPlum,
    tertiary = SoftLavender,
    onTertiary = PureWellnessWhite,
    tertiaryContainer = LightPurpleSurface,
    onTertiaryContainer = PlumRich,
    background = PureWellnessWhite,
    onBackground = DeepPlum,
    surface = PureWellnessWhite,
    onSurface = DeepPlum,
    surfaceVariant = LightPurpleSurface,
    onSurfaceVariant = PlumRich,
    surfaceContainerLowest = PureWellnessWhite,
    surfaceContainerLow = Color(0xFFFAF6FE),
    surfaceContainer = LightPurpleSurface,
    surfaceContainerHigh = SoftLavenderContainer,
    outline = OutlineLight,
    outlineVariant = Color(0xFFEAE0F5),
    error = ErrorRose,
    onError = PureWellnessWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkLavender,
    onPrimary = DarkBackground,
    primaryContainer = Color(0xFF422A5C),
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkBlush,
    onSecondary = DarkBackground,
    secondaryContainer = Color(0xFF5C263D),
    onSecondaryContainer = Color(0xFFFFDCE7),
    tertiary = SoftLavender,
    onTertiary = DarkBackground,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = DarkTextPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = Color(0xFF100A14),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF261C30),
    surfaceContainerHigh = Color(0xFF33273F),
    outline = OutlineDark,
    outlineVariant = Color(0xFF3A2B48),
    error = ErrorRoseDark,
    onError = Color(0xFF690005)
)

@Immutable
data class CycleSemanticColors(
    val actualPeriod: Color,
    val onActualPeriod: Color,
    val predictedPeriod: Color,
    val onPredictedPeriod: Color,
    val estimatedOvulation: Color,
    val onEstimatedOvulation: Color,
    val fertileWindow: Color,
    val menstrualPhase: Color,
    val follicularPhase: Color,
    val ovulatoryPhase: Color,
    val lutealPhase: Color,
    val chartLine: Color,
    val chartFill: Color,
    val gradientStart: Color,
    val gradientEnd: Color
)

private val LightSemanticColors = CycleSemanticColors(
    actualPeriod = Color(0xFFD1346E),
    onActualPeriod = Color(0xFFFFFFFF),
    predictedPeriod = Color(0xFFF9C8D9),
    onPredictedPeriod = Color(0xFF4B152A),
    estimatedOvulation = Color(0xFF834EC9),
    onEstimatedOvulation = Color(0xFFFFFFFF),
    fertileWindow = Color(0xFFE7DAFA),
    menstrualPhase = Color(0xFFD1346E),
    follicularPhase = Color(0xFF9C72D0),
    ovulatoryPhase = Color(0xFF7B43C2),
    lutealPhase = Color(0xFF5E396D),
    chartLine = Color(0xFF834EC9),
    chartFill = Color(0x339C72D0),
    gradientStart = Color(0xFFF6EEFC),
    gradientEnd = Color(0xFFFDEAF1)
)

private val DarkSemanticColors = CycleSemanticColors(
    actualPeriod = Color(0xFFE8568C),
    onActualPeriod = Color(0xFF280614),
    predictedPeriod = Color(0xFF6C2E48),
    onPredictedPeriod = Color(0xFFFFDCE7),
    estimatedOvulation = Color(0xFFB388F5),
    onEstimatedOvulation = Color(0xFF1E0B38),
    fertileWindow = Color(0xFF3B2954),
    menstrualPhase = Color(0xFFE8568C),
    follicularPhase = Color(0xFFCBB1F5),
    ovulatoryPhase = Color(0xFFB388F5),
    lutealPhase = Color(0xFF9E7FB8),
    chartLine = Color(0xFFCBB1F5),
    chartFill = Color(0x33CBB1F5),
    gradientStart = Color(0xFF251A31),
    gradientEnd = Color(0xFF341A29)
)

val LocalCycleSemanticColors = staticCompositionLocalOf { LightSemanticColors }

val CycleCareShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CycleCareTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalCycleSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CycleCareTypography,
            shapes = CycleCareShapes,
            content = content
        )
    }
}
