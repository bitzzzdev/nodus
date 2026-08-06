package com.nodus.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.nodus.app.data.AccentPresets
import com.nodus.app.data.SettingsRepository
import com.nodus.app.domain.model.ThemePreference

private fun accentColorScheme(
    isDark: Boolean,
    accentColor: Color,
): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFF050505),
            primaryContainer = accentColor.copy(alpha = 0.16f),
            onPrimaryContainer = accentColor,
            secondary = accentColor.copy(alpha = 0.85f),
            onSecondary = Color(0xFF050505),
            secondaryContainer = accentColor.copy(alpha = 0.12f),
            onSecondaryContainer = accentColor,
            tertiary = accentColor.copy(alpha = 0.6f),
            onTertiary = Color(0xFF050505),
            background = AmoledBackground,
            onBackground = Color(0xFFF2F2F2),
            surface = AmoledSurface,
            onSurface = Color(0xFFF2F2F2),
            surfaceVariant = AmoledSurfaceVariant,
            onSurfaceVariant = Color(0xFF9E9E9E),
            surfaceContainer = CardSurface,
            surfaceContainerHigh = MediumCardSurface,
            surfaceContainerHighest = HeroCardSurface,
            outline = Color(0xFF2E2E2E),
            outlineVariant = Color(0xFF232323),
            error = Color(0xFFFF9E9E),
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor.copy(alpha = 0.8f),
            onSecondary = Color.White,
            background = LightBackground,
            onBackground = Color(0xFF141414),
            surface = LightSurface,
            onSurface = Color(0xFF141414),
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = Color(0xFF565656),
            surfaceContainer = Color(0xFFECECEC),
            surfaceContainerHigh = Color(0xFFE4E4E4),
            surfaceContainerHighest = Color(0xFFDCDCDC),
            outline = Color(0xFFC0C0C0),
        )
    }
}

@Composable
fun NodusTheme(
    settingsRepository: SettingsRepository,
    content: @Composable () -> Unit,
) {
    val themePreference by settingsRepository.themeFlow.collectAsState()
    val darkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val useDynamic by settingsRepository.dynamicColorFlow.collectAsState()
    val accentIndex by settingsRepository.accentColorFlow.collectAsState()
    val accentColor = AccentPresets[accentIndex].color ?: AccentPresets[0].color!!

    val colorScheme = when {
        useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(LocalContext.current)
            else dynamicLightColorScheme(LocalContext.current)
        else -> accentColorScheme(darkTheme, accentColor)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NodusTypography,
        content = content,
    )
}
