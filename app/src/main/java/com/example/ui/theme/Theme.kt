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
    primary = TangerinePrimary,
    onPrimary = Color.White,
    primaryContainer = PeachContainer,
    onPrimaryContainer = OnPeachContainer,
    secondary = SkyTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = MintContainer,
    onSecondaryContainer = OnMintContainer,
    tertiary = SunnyYellowTertiary,
    onTertiary = Color(0xFF422C00),
    tertiaryContainer = CreamYellowContainer,
    onTertiaryContainer = OnCreamYellowContainer,
    background = CreamBackground,
    onBackground = WarmInk,
    surface = WarmSurface,
    onSurface = WarmInk,
    surfaceVariant = SoftPaperVariant,
    onSurfaceVariant = MutedBrown,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFBF6),
    surfaceContainer = Color(0xFFFFF4E8),
    surfaceContainerHigh = Color(0xFFFAEEE0),
    surfaceContainerHighest = Color(0xFFF3E5D5),
    outline = WarmOutline,
    outlineVariant = Color(0xFFEEE3D4),
    error = SoftCoralError,
    onError = Color.White,
    errorContainer = SoftCoralContainer,
    onErrorContainer = Color(0xFF680003),
)

private val DarkColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = Color(0xFF3E1907),
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = Color(0xFFFFDBCB),
    secondary = NightSecondary,
    onSecondary = Color(0xFF003735),
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = Color(0xFF9DF2EE),
    tertiary = NightTertiary,
    onTertiary = Color(0xFF3C2D00),
    tertiaryContainer = NightTertiaryContainer,
    onTertiaryContainer = Color(0xFFFFE599),
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightMuted,
    surfaceContainerLowest = Color(0xFF14110F),
    surfaceContainerLow = Color(0xFF211C18),
    surfaceContainer = Color(0xFF28221D),
    surfaceContainerHigh = Color(0xFF312A24),
    surfaceContainerHighest = Color(0xFF3B332C),
    outline = NightOutline,
    outlineVariant = Color(0xFF383029),
    error = Color(0xFFFF8989),
    onError = Color(0xFF5D0002),
    errorContainer = Color(0xFF5C1E1E),
    onErrorContainer = Color(0xFFFFDAD6),
)

val JournalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun YuanqiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Use our intentional warm stationery palette rather than overriding with random wallpaper colors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = JournalShapes,
        content = content,
    )
}
