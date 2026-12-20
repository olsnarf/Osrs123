package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorTokenHighest = androidx.compose.ui.graphics.Color(0xFF383024)

private val ElvargDarkColorScheme =
  darkColorScheme(
    primary = GoldPrimary,
    onPrimary = OnGold,
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldBright,
    secondary = HerbEmerald,
    onSecondary = StoneVoid,
    secondaryContainer = HerbContainer,
    onSecondaryContainer = ParchmentLight,
    tertiary = PrayerCyan,
    onTertiary = StoneVoid,
    tertiaryContainer = PrayerContainer,
    onTertiaryContainer = ParchmentLight,
    background = StoneVoid,
    onBackground = ParchmentLight,
    surface = StoneDeep,
    onSurface = ParchmentLight,
    surfaceVariant = StoneElevated,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = StoneVoid,
    surfaceContainerLow = StoneDeep,
    surfaceContainer = StoneSurface,
    surfaceContainerHigh = StoneElevated,
    surfaceContainerHighest = ColorTokenHighest,
    outline = StoneBorder,
    outlineVariant = StoneBorderStrong,
    error = HealthCrimson,
    onError = ParchmentLight,
    errorContainer = HealthContainer,
    onErrorContainer = ParchmentLight,
  )

val ElvargShapes =
  Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
  )

@Composable
fun ElvargTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ElvargDarkColorScheme,
    typography = ElvargTypography,
    shapes = ElvargShapes,
    content = content,
  )
}
