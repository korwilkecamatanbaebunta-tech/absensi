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
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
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
    surfaceContainerLow = Color(0xFFF3F6F3),
    surfaceContainer = SoftSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE5EBE7),
    surfaceContainerHighest = Color(0xFFDCE3DF),
    outline = HairlineOutline,
    outlineVariant = SubtleOutlineVariant,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonOnContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = Color(0xFF00382C),
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = EmeraldDarkOnContainer,
    secondary = SlateDarkSecondary,
    onSecondary = Color(0xFF082032),
    secondaryContainer = SlateDarkContainer,
    onSecondaryContainer = Color(0xFFD2E4F5),
    tertiary = GoldDarkTertiary,
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = GoldDarkContainer,
    onTertiaryContainer = Color(0xFFFFDEA0),
    background = DarkForestBackground,
    onBackground = DarkInkOnSurface,
    surface = DarkForestSurface,
    onSurface = DarkInkOnSurface,
    surfaceVariant = DarkForestSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLowest = Color(0xFF0B110E),
    surfaceContainerLow = DarkForestSurface,
    surfaceContainer = Color(0xFF192620),
    surfaceContainerHigh = Color(0xFF21312A),
    surfaceContainerHighest = Color(0xFF293B33),
    outline = DarkOutline,
    outlineVariant = Color(0xFF22312B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
