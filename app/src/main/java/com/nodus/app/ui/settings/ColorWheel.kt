package com.nodus.app.ui.settings

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.hsv
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A hue/saturation color wheel with an independent value (brightness) slider.
 * Dragging anywhere on the wheel picks hue + saturation; the slider sets value.
 */
@Composable
fun ColorWheel(
    color: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
    wheelSize: Dp = 220.dp,
) {
    val hsv = remember(color) {
        FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) }
    }
    var hue by remember(color) { mutableStateOf(hsv[0]) }
    var saturation by remember(color) { mutableStateOf(hsv[1]) }
    var value by remember(color) { mutableStateOf(hsv[2]) }

    fun pick(position: Offset, size: Float) {
        val center = size / 2f
        val dx = position.x - center
        val dy = position.y - center
        val distance = hypot(dx, dy)
        val radius = center
        if (distance <= radius && radius > 0f) {
            hue = ((atan2(dy, dx) * 180.0 / PI).toFloat() + 360f) % 360f
            saturation = (distance / radius).coerceIn(0f, 1f)
            onColorChange(hsv(hue, saturation, value))
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Canvas(
                modifier = Modifier
                    .size(wheelSize)
                    .pointerInput(color) {
                        detectTapGestures { pos ->
                            pick(pos, size.width.toFloat())
                        }
                    }
                    .pointerInput(color) {
                        detectDragGestures { change, _ ->
                            pick(change.position, size.width.toFloat())
                            change.consume()
                        }
                    },
            ) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = hueSpectrum(),
                        center = center,
                    ),
                    radius = radius,
                    center = center,
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )

                drawCircle(
                    color = Color.Black.copy(alpha = 1f - value),
                    radius = radius,
                    center = center,
                )

                val angle = hue * PI / 180.0
                val dotRadius = radius * saturation
                val dot = Offset(
                    x = center.x + (cos(angle) * dotRadius).toFloat(),
                    y = center.y + (sin(angle) * dotRadius).toFloat(),
                )
                drawCircle(
                    color = Color.White,
                    radius = 7f,
                    center = dot,
                )
                drawCircle(
                    color = hsv(hue, saturation, value),
                    radius = 5f,
                    center = dot,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Slider(
            value = value,
            onValueChange = {
                value = it
                onColorChange(hsv(hue, saturation, it))
            },
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = hsv(hue, saturation, 1f),
                activeTrackColor = hsv(hue, saturation, 1f),
            ),
        )
    }
}

private fun hueSpectrum(): List<Color> = listOf(
    Color.Red,
    Color.Yellow,
    Color.Green,
    Color.Cyan,
    Color.Blue,
    Color.Magenta,
    Color.Red,
)
