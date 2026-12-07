package com.example.leech.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LeechDarkColors = darkColorScheme(
    primary = MutedRose,
    onPrimary = FieldBackground,
    background = WarmGray,
    onBackground = FieldBackground,
    surface = WarmGray,
    surfaceContainer = ShipmentCardBackground,
    onSurface = FieldBackground,
    onSurfaceVariant = FieldBackground,
    surfaceVariant = FieldBackground,
    inverseOnSurface = FieldText,
    error = ErrorRose
)

private val LeechLightColors = lightColorScheme(
    primary = MutedRose,
    onPrimary = FieldBackground,
    secondary = FieldText,
    background = FieldBackground,
    onBackground = WarmGray,
    surface = FieldBackground,
    surfaceContainer = LightShipmentCardBackground,
    onSurface = WarmGray,
    onSurfaceVariant = FieldText,
    surfaceVariant = LightShipmentCardBackground,
    outline = FieldText
)

@Composable
fun LeechTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) LeechDarkColors else LeechLightColors,
        typography = Typography,
        content = content
    )
}
