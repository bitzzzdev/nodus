package com.nodus.app.ui.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.nodus.app.data.SettingsRepository

/** Thin wrapper over Compose haptics so every interaction can go through one place. */
class HapticController(
    private val haptic: HapticFeedback,
    enabled: Boolean,
    intensity: Float,
) {
    private val active = enabled && intensity > 0.05f

    fun select() = trigger(HapticFeedbackType.LongPress)
    fun createBlock() = trigger(HapticFeedbackType.ContextClick)
    fun snap() = trigger(HapticFeedbackType.ContextClick)
    fun connect() = trigger(HapticFeedbackType.TextHandleMove)
    fun move() = trigger(HapticFeedbackType.TextHandleMove)
    fun zoomMilestone() = trigger(HapticFeedbackType.TextHandleMove)
    fun success() = trigger(HapticFeedbackType.ContextClick)
    fun error() = trigger(HapticFeedbackType.LongPress)
    fun delete() = trigger(HapticFeedbackType.LongPress)

    private fun trigger(type: HapticFeedbackType) {
        if (active) {
            runCatching { haptic.performHapticFeedback(type) }
        }
    }
}

@Composable
fun rememberHapticController(settingsRepository: SettingsRepository): HapticController {
    val haptic = LocalHapticFeedback.current
    val enabled by settingsRepository.hapticsEnabledFlow.collectAsState()
    val intensity by settingsRepository.hapticsIntensityFlow.collectAsState()
    return remember(haptic, enabled, intensity) {
        HapticController(haptic, enabled, intensity)
    }
}