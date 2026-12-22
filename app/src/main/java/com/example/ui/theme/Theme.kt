package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OrateurLightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = IndigoOnPrimary,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = IndigoOnContainer,
    secondary = AmberSecondary,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = CyanTertiary,
    onTertiary = CyanOnTertiary,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = CyanOnContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = AlertSoftRed
)

private val OrateurDarkColorScheme = darkColorScheme(
    primary = DarkIndigoPrimary,
    onPrimary = DarkIndigoOnPrimary,
    primaryContainer = DarkIndigoContainer,
    onPrimaryContainer = DarkIndigoOnContainer,
    secondary = DarkAmberSecondary,
    onSecondary = DarkAmberOnSecondary,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = DarkAmberOnContainer,
    tertiary = DarkCyanTertiary,
    onTertiary = DarkCyanOnTertiary,
    background = PupitreNightBg,
    onBackground = PupitreTextPrimary,
    surface = PupitreSurface,
    onSurface = PupitreTextPrimary,
    surfaceVariant = PupitreSurfaceElevated,
    onSurfaceVariant = PupitreTextSecondary,
    outline = PupitreOutline,
    error = AlertSoftRed
)

val OrateurShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun OrateurMindTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) OrateurDarkColorScheme else OrateurLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OrateurTypography,
        shapes = OrateurShapes,
        content = content
    )
}
