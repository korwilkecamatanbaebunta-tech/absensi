package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RoyalBluePrimary,
    onPrimary = RoyalBlueOnPrimary,
    primaryContainer = RoyalBlueContainer,
    onPrimaryContainer = RoyalBlueOnContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateContainer,
    onSecondaryContainer = SlateOnContainer,
    tertiary = GoldTertiary,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = GoldOnContainer,
    background = IvoryBackground,
    onBackground = InkOnSurface,
    surface = CrispSurface,
    onSurface = InkOnSurface,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedOnSurfaceVariant,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = Color(0xFFF5FAFF),
    surfaceContainer = SoftSurfaceVariant,
    surfaceContainerHigh = Color(0xFFD9E9FB),
    surfaceContainerHighest = Color(0xFFCCE1F8),
    outline = HairlineOutline,
    outlineVariant = SubtleOutlineVariant,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonOnContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = RoyalBlueDarkPrimary,
    onPrimary = Color(0xFF00275B),
    primaryContainer = RoyalBlueDarkContainer,
    onPrimaryContainer = RoyalBlueDarkOnContainer,
    secondary = SlateDarkSecondary,
    onSecondary = Color(0xFF06234B),
    secondaryContainer = SlateDarkContainer,
    onSecondaryContainer = Color(0xFFD2E6FF),
    tertiary = GoldDarkTertiary,
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = GoldDarkContainer,
    onTertiaryContainer = Color(0xFFFFE0A3),
    background = DarkForestBackground,
    onBackground = DarkInkOnSurface,
    surface = DarkForestSurface,
    onSurface = DarkInkOnSurface,
    surfaceVariant = DarkForestSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLowest = Color(0xFF040D1B),
    surfaceContainerLow = DarkForestSurface,
    surfaceContainer = Color(0xFF122645),
    surfaceContainerHigh = Color(0xFF183157),
    surfaceContainerHighest = Color(0xFF1F3C69),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1A3154),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AbsenBentennaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
