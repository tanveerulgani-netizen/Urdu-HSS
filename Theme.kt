package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RoyalNavy,
    onPrimary = OnRoyalNavy,
    primaryContainer = SoftNavyTint,
    onPrimaryContainer = OnSoftNavyTint,
    secondary = HeritageGold,
    onSecondary = OnHeritageGold,
    secondaryContainer = SoftGoldTint,
    onSecondaryContainer = OnSoftGoldTint,
    tertiary = ScholarMaroon,
    onTertiary = OnScholarMaroon,
    tertiaryContainer = SoftMaroonTint,
    onTertiaryContainer = OnSoftMaroonTint,
    background = ParchmentBg,
    onBackground = InkNavy,
    surface = ParchmentBg,
    onSurface = InkNavy,
    surfaceVariant = WarmParchmentVariant,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = CrispIvory,
    surfaceContainerLow = CrispIvory,
    surfaceContainer = CrispIvory,
    surfaceContainerHigh = WarmParchmentVariant,
    surfaceContainerHighest = SoftParchmentOutline,
    outline = HairlineParchment,
    outlineVariant = SoftParchmentOutline,
    error = CrimsonError,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = NavyLight,
    onPrimary = OnNavyDark,
    primaryContainer = NavyContainerDark,
    onPrimaryContainer = OnNavyContainerDark,
    secondary = GoldLight,
    onSecondary = OnGoldDark,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = OnGoldContainerDark,
    tertiary = MaroonLight,
    onTertiary = OnMaroonDark,
    tertiaryContainer = MaroonContainerDark,
    onTertiaryContainer = OnMaroonContainerDark,
    background = MidnightBgDark,
    onBackground = IvoryLightDark,
    surface = MidnightBgDark,
    onSurface = IvoryLightDark,
    surfaceVariant = CardElevatedNavyDark,
    onSurfaceVariant = MutedLightSlate,
    surfaceContainerLowest = MidnightBgDark,
    surfaceContainerLow = CardNavyDark,
    surfaceContainer = CardNavyDark,
    surfaceContainerHigh = CardElevatedNavyDark,
    surfaceContainerHighest = OutlineNavyDark,
    outline = OutlineNavyDark,
    outlineVariant = SoftOutlineNavyDark,
)

val ScholarlyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ScholarlyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = ScholarlyTypography,
        shapes = ScholarlyShapes,
        content = content,
    )
}
