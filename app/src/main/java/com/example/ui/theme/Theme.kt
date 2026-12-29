package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val RouterDarkColorScheme = darkColorScheme(
    primary = ElectricBlueBright,
    onPrimary = PureWhite,
    primaryContainer = ElectricBlueDim,
    onPrimaryContainer = SoftWhite,
    secondary = CyanAccent,
    onSecondary = NavyDeep,
    secondaryContainer = CyanGlow,
    onSecondaryContainer = PureWhite,
    tertiary = EmeraldOnline,
    onTertiary = NavyDeep,
    background = NavyDeep,
    onBackground = SoftWhite,
    surface = NavySurface,
    onSurface = SoftWhite,
    surfaceVariant = NavyCard,
    onSurfaceVariant = LightGray,
    surfaceContainerLowest = NavyDeep,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyCardElevated,
    surfaceContainerHighest = NavyBorder,
    outline = NavyBorder,
    outlineVariant = NavyCardElevated,
    error = RoseDanger,
    onError = PureWhite
)

private val RouterLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = ColorMix.BlueWash,
    onPrimaryContainer = NavyDeep,
    secondary = CyanGlow,
    onSecondary = PureWhite,
    secondaryContainer = ColorMix.CyanWash,
    onSecondaryContainer = NavyDeep,
    tertiary = EmeraldOnline,
    onTertiary = PureWhite,
    background = LightBg,
    onBackground = InkDark,
    surface = LightSurface,
    onSurface = InkDark,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightOutline,
    outline = LightOutline,
    outlineVariant = LightSurfaceVariant,
    error = RoseDanger,
    onError = PureWhite
)

private object ColorMix {
    val BlueWash = androidx.compose.ui.graphics.Color(0xFFDBEAFE)
    val CyanWash = androidx.compose.ui.graphics.Color(0xFFCFFAFE)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RouterSalahovichTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RouterDarkColorScheme else RouterLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
