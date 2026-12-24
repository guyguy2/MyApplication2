package com.happypuppy.memorylights.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.happypuppy.memorylights.domain.enums.ThemeMode
import com.happypuppy.memorylights.platform.rememberReducedMotionEnabled

@Composable
fun MyApplicationTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    hapticsEnabled: Boolean = true,
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemReducedMotion = rememberReducedMotionEnabled()
    val reducedMotion = reducedMotionOverride ?: systemReducedMotion
    val resolvedThemeMode = themeMode.resolve(isSystemInDarkTheme())
    val typography = rememberAppTypography()

    val colorScheme = when (resolvedThemeMode) {
        ThemeMode.AMOLED -> AmoledColorScheme
        ThemeMode.DARK, ThemeMode.SYSTEM -> DarkMaterialColorScheme
        ThemeMode.LIGHT -> LightMaterialColorScheme
    }
    val accentColors = when (resolvedThemeMode) {
        ThemeMode.LIGHT -> LightGameAccentColors
        ThemeMode.AMOLED, ThemeMode.DARK, ThemeMode.SYSTEM -> DefaultGameAccentColors
    }
    val particleColors = when (resolvedThemeMode) {
        ThemeMode.LIGHT -> LightCelebrationParticleColors
        ThemeMode.AMOLED, ThemeMode.DARK, ThemeMode.SYSTEM -> CelebrationParticleColors
    }

    CompositionLocalProvider(
        LocalGameAccentColors provides accentColors,
        LocalCelebrationParticleColors provides particleColors,
        LocalReducedMotion provides reducedMotion,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalIsDarkTheme provides (resolvedThemeMode != ThemeMode.LIGHT),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}
