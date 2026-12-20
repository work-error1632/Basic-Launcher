package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val PureBlack = Color(0xFF000000)
private val OledSurface = Color(0xFF0B0C0D)
private val OledHairline = Color(0xFF1F2224)

private val StillDarkColorScheme = darkColorScheme(
    primary = MonoLight,
    onPrimary = Obsidian,
    primaryContainer = MonoContainerDark,
    onPrimaryContainer = Alabaster,
    secondary = AlabasterMuted,
    onSecondary = Obsidian,
    secondaryContainer = SlateSurface,
    onSecondaryContainer = Alabaster,
    tertiary = AlabasterMuted,
    error = QuietTerracotta,
    background = Obsidian,
    onBackground = Alabaster,
    surface = Charcoal,
    onSurface = Alabaster,
    surfaceVariant = Graphite,
    onSurfaceVariant = AlabasterMuted,
    outline = SlateBorder,
    outlineVariant = Color(0xFF23272B)
)

private val StillOledColorScheme = darkColorScheme(
    primary = MonoLight,
    onPrimary = PureBlack,
    primaryContainer = Color(0xFF17191B),
    onPrimaryContainer = Alabaster,
    secondary = AlabasterMuted,
    onSecondary = PureBlack,
    secondaryContainer = OledSurface,
    onSecondaryContainer = Alabaster,
    tertiary = AlabasterMuted,
    error = QuietTerracotta,
    background = PureBlack,
    onBackground = Alabaster,
    surface = OledSurface,
    onSurface = Alabaster,
    surfaceVariant = Color(0xFF141618),
    onSurfaceVariant = AlabasterMuted,
    outline = OledHairline,
    outlineVariant = OledHairline
)

private val StillLightColorScheme = lightColorScheme(
    primary = MonoDark,
    onPrimary = Linen,
    primaryContainer = MonoContainerLight,
    onPrimaryContainer = Ink,
    secondary = InkMuted,
    onSecondary = Linen,
    secondaryContainer = Stone,
    onSecondaryContainer = Ink,
    tertiary = InkMuted,
    error = QuietTerracotta,
    background = Alabaster,
    onBackground = Ink,
    surface = Linen,
    onSurface = Ink,
    surfaceVariant = Stone,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFD5D1C8),
    outlineVariant = Color(0xFFE2DFD7)
)

val StillShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun StillTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    oledTheme: Boolean = false,
    dynamicColor: Boolean = false,
    font: LauncherFont = LauncherFont.INTER,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        oledTheme -> StillOledColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> StillDarkColorScheme
        else -> StillLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildStillTypography(font),
        shapes = StillShapes,
        content = content
    )
}
