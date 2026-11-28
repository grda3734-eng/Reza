package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AshveilDarkColorScheme = darkColorScheme(
    primary = EyeGlowWhite,
    onPrimary = VoidBlack,
    primaryContainer = SlateCard,
    onPrimaryContainer = PaleAsh,
    secondary = FogMist,
    onSecondary = VoidBlack,
    secondaryContainer = AshSurface,
    onSecondaryContainer = PaleAsh,
    tertiary = EmberAmber,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = PaleAsh,
    surface = AbyssDark,
    onSurface = PaleAsh,
    surfaceVariant = AshSurface,
    onSurfaceVariant = FogMist,
    outline = HairlineBorder,
    error = RustDanger,
    onError = EyeGlowWhite
)

@Composable
fun AshveilTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AshveilDarkColorScheme,
        typography = AshveilTypography,
        content = content
    )
}
