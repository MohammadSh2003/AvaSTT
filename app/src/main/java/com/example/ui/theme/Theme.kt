package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val AvaDarkColorScheme = darkColorScheme(
    primary = WalkmanBlue,
    onPrimary = WalkmanVoid,
    primaryContainer = WalkmanRoyalBlue,
    onPrimaryContainer = WalkmanTextPrimary,
    secondary = WalkmanPurple,
    onSecondary = WalkmanTextPrimary,
    secondaryContainer = WalkmanSurfaceHigh,
    onSecondaryContainer = WalkmanTextPrimary,
    tertiary = WalkmanPink,
    onTertiary = WalkmanTextPrimary,
    background = WalkmanVoid,
    onBackground = WalkmanTextPrimary,
    surface = WalkmanMidnight,
    onSurface = WalkmanTextPrimary,
    surfaceVariant = WalkmanSurface,
    onSurfaceVariant = WalkmanTextSecondary,
    surfaceContainerLowest = WalkmanVoid,
    surfaceContainerLow = WalkmanMidnight,
    surfaceContainer = WalkmanNavy,
    surfaceContainerHigh = WalkmanSurface,
    surfaceContainerHighest = WalkmanSurfaceHigh,
    outline = WalkmanOutline,
    outlineVariant = WalkmanOutlineSubtle,
    error = WalkmanError,
    onError = WalkmanVoid
)

private val AvaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AvaTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = AvaDarkColorScheme,
            typography = AvaTypography,
            shapes = AvaShapes,
            content = content
        )
    }
}
