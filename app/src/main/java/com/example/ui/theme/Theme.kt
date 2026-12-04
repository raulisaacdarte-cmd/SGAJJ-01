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

private val SgajjLightColorScheme = lightColorScheme(
    primary = AjjNavy,
    onPrimary = AjjWhite,
    primaryContainer = AjjNavyContainer,
    onPrimaryContainer = AjjOnNavyContainer,
    secondary = AjjGold,
    onSecondary = AjjWhite,
    secondaryContainer = AjjGoldContainer,
    onSecondaryContainer = AjjOnGoldContainer,
    tertiary = AjjNavyLight,
    onTertiary = AjjWhite,
    background = AjjWhite,
    onBackground = AjjTextPrimary,
    surface = AjjWhite,
    onSurface = AjjTextPrimary,
    surfaceVariant = AjjSurfaceContainer,
    onSurfaceVariant = AjjTextSecondary,
    surfaceContainerLowest = AjjWhite,
    surfaceContainerLow = AjjSurface,
    surfaceContainer = AjjSurfaceContainer,
    surfaceContainerHigh = AjjSurfaceContainerHigh,
    outline = AjjOutline,
    outlineVariant = AjjOutlineVariant,
    error = AjjError,
    onError = Color.White,
    errorContainer = AjjErrorContainer,
    onErrorContainer = AjjError
)

private val SgajjDarkColorScheme = darkColorScheme(
    primary = AjjGoldSoft,
    onPrimary = AjjNavy,
    primaryContainer = AjjNavyLight,
    onPrimaryContainer = AjjDarkTextPrimary,
    secondary = AjjGold,
    onSecondary = AjjNavy,
    secondaryContainer = Color(0xFF3B2E0D),
    onSecondaryContainer = AjjGoldContainer,
    tertiary = AjjNavyContainer,
    onTertiary = AjjNavy,
    background = AjjDarkBackground,
    onBackground = AjjDarkTextPrimary,
    surface = AjjDarkSurface,
    onSurface = AjjDarkTextPrimary,
    surfaceVariant = AjjDarkSurfaceContainer,
    onSurfaceVariant = AjjDarkTextSecondary,
    surfaceContainer = AjjDarkSurfaceContainer,
    outline = AjjGoldSoft,
    outlineVariant = Color(0xFF283B5E),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

val SgajjShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SgajjTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SgajjDarkColorScheme else SgajjLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SgajjTypography,
        shapes = SgajjShapes,
        content = content
    )
}
