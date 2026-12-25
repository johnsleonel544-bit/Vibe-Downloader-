package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

val VybeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val VybeDarkColorScheme = darkColorScheme(
    primary = VybeAccent,
    onPrimary = VybeOnAccent,
    primaryContainer = VybeAccentContainer,
    onPrimaryContainer = VybeAccent,
    secondary = VybeTextPrimary,
    onSecondary = VybeBackground,
    secondaryContainer = VybeSurfaceElevated,
    onSecondaryContainer = VybeTextPrimary,
    tertiary = VybeInfo,
    onTertiary = VybeBackground,
    tertiaryContainer = VybeInfoContainer,
    onTertiaryContainer = VybeInfo,
    background = VybeBackground,
    onBackground = VybeTextPrimary,
    surface = VybeBackgroundSecondary,
    onSurface = VybeTextPrimary,
    surfaceVariant = VybeSurface,
    onSurfaceVariant = VybeTextSecondary,
    surfaceContainerLowest = VybeBackground,
    surfaceContainerLow = VybeBackgroundSecondary,
    surfaceContainer = VybeSurface,
    surfaceContainerHigh = VybeSurfaceElevated,
    surfaceContainerHighest = VybeSurfaceHighest,
    outline = VybeBorder,
    outlineVariant = VybeBorderSubtle,
    error = VybeError,
    onError = VybeBackground,
    errorContainer = VybeErrorContainer,
    onErrorContainer = VybeError,
)

@Composable
fun VybeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VybeDarkColorScheme,
        typography = VybeTypography,
        shapes = VybeShapes,
        content = content,
    )
}
