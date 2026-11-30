package com.example.ui.components.joystick

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.config.RoverDefaults
import com.example.ui.theme.EmeraldGlow
import kotlin.math.abs
import kotlin.math.min

/**
 * Right Dual-Joystick Pad: Horizontal Steering Axis (Left < / Right >) with 4-stage haptics.
 */
@Composable
fun HorizontalAxisJoystick(
    axisX: Float,
    hapticEnabled: Boolean,
    onAxisChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val currentOnChange by rememberUpdatedState(onAxisChange)
    val currentHaptic by rememberUpdatedState(hapticEnabled)
    var isPressed by remember { mutableStateOf(false) }
    val whiteInk = MaterialTheme.colorScheme.onBackground

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = "Joystick horizontal de dirección izquierda y derecha" }
            .testTag("joystick_horizontal_steering"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        var previousZone = 0
                        var wasAtEdge = false

                        fun emitFromX(posX: Float) {
                            val centerX = size.width / 2f
                            val radius = (min(size.width, size.height) / 2f) * 0.72f
                            if (radius <= 1f) return
                            val normalized = ((posX - centerX) / radius).coerceIn(-1f, 1f)
                            val boosted = boostAxisInput(normalized)
                            val newZone = axisToZone(boosted)
                            val isAtEdge = abs(normalized) >= RoverDefaults.AXIS_EDGE_DETENT_THRESHOLD
                            dispatchZoneHaptic(view, currentHaptic, previousZone, newZone, wasAtEdge, isAtEdge)
                            previousZone = newZone
                            wasAtEdge = isAtEdge
                            currentOnChange(boosted)
                        }

                        emitFromX(down.position.x)
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            if (change != null && change.pressed) {
                                emitFromX(change.position.x)
                                change.consume()
                            } else {
                                break
                            }
                        }

                        isPressed = false
                        if (currentHaptic && previousZone != 0) {
                            view.triggerJoystickHaptic(JoystickHapticEvent.RETURN_NEUTRAL)
                        }
                        currentOnChange(0f)
                    }
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (min(size.width, size.height) / 2f) * 0.98f

            drawEmeraldHaloBase(center = center, radius = radius, isActive = isPressed)
            if (isPressed && abs(axisX) > 0.15f) {
                drawDirectionalGlow(
                    glowCenter = Offset(center.x + (axisX * radius * 0.48f), center.y),
                    radius = radius
                )
            }

            val lineHalfSpan = radius * 0.78f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, whiteInk.copy(alpha = 0.42f), Color.Transparent),
                    startY = center.y - lineHalfSpan,
                    endY = center.y + lineHalfSpan
                ),
                start = Offset(center.x, center.y - lineHalfSpan),
                end = Offset(center.x, center.y + lineHalfSpan),
                strokeWidth = 1.2.dp.toPx()
            )

            val chevronOffset = radius * 0.44f
            val chevronHalfH = radius * 0.17f
            val chevronHalfW = radius * 0.10f
            val stroke = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            val leftPath = Path().apply {
                val cx = center.x - chevronOffset
                moveTo(cx + chevronHalfW, center.y - chevronHalfH)
                lineTo(cx - chevronHalfW, center.y)
                lineTo(cx + chevronHalfW, center.y + chevronHalfH)
            }
            drawPath(leftPath, color = if (axisX < -RoverDefaults.AXIS_DEADZONE) EmeraldGlow else whiteInk, style = stroke)

            val rightPath = Path().apply {
                val cx = center.x + chevronOffset
                moveTo(cx - chevronHalfW, center.y - chevronHalfH)
                lineTo(cx + chevronHalfW, center.y)
                lineTo(cx - chevronHalfW, center.y + chevronHalfH)
            }
            drawPath(rightPath, color = if (axisX > RoverDefaults.AXIS_DEADZONE) EmeraldGlow else whiteInk, style = stroke)
        }
    }
}
