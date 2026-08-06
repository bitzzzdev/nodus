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
            onPrimary = Color.White,
            primaryContainer = accentColor.copy(alpha = 0.3f),
            onPrimaryContainer = accentColor,
            secondary = accentColor.copy(alpha = 0.8f),
            onSecondary = Color.White,
            secondaryContainer = accentColor.copy(alpha = 0.2f),
            onSecondaryContainer = accentColor,
            tertiary = accentColor.copy(alpha = 0.6f),
            onTertiary = Color.White,
            background = AmoledBackground,
            onBackground = Color(0xFFE9E8F0),
            surface = AmoledSurface,
            onSurface = Color(0xFFE9E8F0),
            surfaceVariant = AmoledSurfaceVariant,
            onSurfaceVariant = Color(0xFFC6C3D4),
            surfaceContainer = AmoledSurfaceContainer,
            outline = Color(0xFF3D3B4D),
            error = Color(0xFFFFB4AB),
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor.copy(alpha = 0.8f),
            onSecondary = Color.White,
            background = LightBackground,
            onBackground = Color(0xFF1C1B22),
            surface = LightSurface,
            onSurface = Color(0xFF1C1B22),
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = Color(0xFF4B4956),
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