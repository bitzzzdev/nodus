package com.nodus.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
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
import com.nodus.app.data.SettingsRepository
import com.nodus.app.domain.model.ThemePreference

private val DarkColorScheme = darkColorScheme(
    primary = NodusViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A148C),
    onPrimaryContainer = NodusPurple,
    secondary = NodusTeal,
    onSecondary = Color(0xFF00201A),
    secondaryContainer = Color(0xFF00352C),
    onSecondaryContainer = NodusTeal,
    tertiary = NodusCyan,
    onTertiary = Color(0xFF00363D),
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

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    secondary = LightSecondary,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = Color(0xFF1C1B22),
    surface = LightSurface,
    onSurface = Color(0xFF1C1B22),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF4B4956),
)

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
    val colorScheme = when {
        useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(LocalContext.current)
            else dynamicLightColorScheme(LocalContext.current)
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NodusTypography,
        content = content,
    )
}