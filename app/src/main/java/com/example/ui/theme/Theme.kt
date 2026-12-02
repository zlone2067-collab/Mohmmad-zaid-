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
    primary = Navy900,
    onPrimary = PureWhite,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    secondary = Violet600,
    onSecondary = PureWhite,
    secondaryContainer = Violet100,
    onSecondaryContainer = Violet700,
    tertiary = Violet500,
    onTertiary = PureWhite,
    tertiaryContainer = Violet50,
    onTertiaryContainer = Violet700,
    background = Slate50,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    outline = Slate200,
    outlineVariant = Slate200,
    error = Crimson600,
    onError = PureWhite,
    errorContainer = Crimson100,
    onErrorContainer = Crimson600
)

private val DarkColorScheme = darkColorScheme(
    primary = Violet400,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = PureWhite,
    secondary = Violet500,
    onSecondary = PureWhite,
    secondaryContainer = DarkElevated,
    onSecondaryContainer = Violet200,
    tertiary = Violet400,
    onTertiary = Navy950,
    background = DarkCanvas,
    onBackground = PureWhite,
    surface = DarkCard,
    onSurface = PureWhite,
    surfaceVariant = DarkElevated,
    onSurfaceVariant = Navy200,
    outline = Navy700,
    outlineVariant = Navy800,
    error = Crimson600,
    onError = PureWhite,
    errorContainer = Crimson600.copy(alpha = 0.25f),
    onErrorContainer = Crimson100
)

val EduSphereShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EduSphereTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = EduSphereTypography,
        shapes = EduSphereShapes,
        content = content
    )
}
