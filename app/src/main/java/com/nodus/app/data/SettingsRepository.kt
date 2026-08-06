package com.nodus.app.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.nodus.app.domain.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** User-facing settings persisted in SharedPreferences, exposed as [StateFlow]s. */
class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _themeFlow = MutableStateFlow(
        ThemePreference.valueOf(prefs.getString(KEY_THEME, ThemePreference.DARK.name)!!),
    )
    val themeFlow: StateFlow<ThemePreference> = _themeFlow.asStateFlow()

    private val _dynamicColorFlow = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC, false))
    val dynamicColorFlow: StateFlow<Boolean> = _dynamicColorFlow.asStateFlow()

    private val _hapticsEnabledFlow = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS, true))
    val hapticsEnabledFlow: StateFlow<Boolean> = _hapticsEnabledFlow.asStateFlow()

    private val _hapticsIntensityFlow = MutableStateFlow(prefs.getFloat(KEY_HAPTICS_INTENSITY, 0.6f))
    val hapticsIntensityFlow: StateFlow<Float> = _hapticsIntensityFlow.asStateFlow()

    private val _accentColorFlow = MutableStateFlow(prefs.getInt(KEY_ACCENT_COLOR, 0))
    val accentColorFlow: StateFlow<Int> = _accentColorFlow.asStateFlow()

    fun setTheme(pref: ThemePreference) {
        prefs.edit().putString(KEY_THEME, pref.name).apply()
        _themeFlow.value = pref
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC, enabled).apply()
        _dynamicColorFlow.value = enabled
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
        _hapticsEnabledFlow.value = enabled
    }

    fun setHapticsIntensity(value: Float) {
        prefs.edit().putFloat(KEY_HAPTICS_INTENSITY, value.coerceIn(0f, 1f)).apply()
        _hapticsIntensityFlow.value = value.coerceIn(0f, 1f)
    }

    fun setAccentColor(index: Int) {
        prefs.edit().putInt(KEY_ACCENT_COLOR, index).apply()
        _accentColorFlow.value = index
    }

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_HAPTICS_INTENSITY = "haptics_intensity"
        const val KEY_ACCENT_COLOR = "accent_color"
    }
}

/** Predefined accent color presets for the app. */
val AccentPresets = listOf(
    AccentPreset("Violet", Color(0xFF7C4DFF)),
    AccentPreset("Purple", Color(0xFFB388FF)),
    AccentPreset("Cyan", Color(0xFF18FFFF)),
    AccentPreset("Teal", Color(0xFF64FFDA)),
    AccentPreset("Pink", Color(0xFFFF80AB)),
    AccentPreset("Orange", Color(0xFFFF8A65)),
    AccentPreset("Amber", Color(0xFFFFD54F)),
    AccentPreset("Green", Color(0xFF81C784)),
    AccentPreset("Red", Color(0xFFE57373)),
    AccentPreset("Blue", Color(0xFF64B5F6)),
    AccentPreset("Custom", null), // null indicates custom color picker
)

data class AccentPreset(val name: String, val color: Color?)