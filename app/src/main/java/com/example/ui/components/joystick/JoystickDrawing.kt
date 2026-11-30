package com.example.ui.components.joystick

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldGlowSoft
import com.example.ui.theme.OledBlack

/**
 * Shared OLED radial emerald halo and directional glow drawing primitives for dual joystick pads.
 */
internal fun DrawScope.drawEmeraldHaloBase(
    center: Offset,
    radius: Float,
    isActive: Boolean
) {
    val peakEmerald = if (isActive) {
        EmeraldGlow.copy(alpha = 0.78f)
    } else {
        EmeraldGlowSoft.copy(alpha = 0.92f)
    }
    val midEmerald = EmeraldGlowSoft.copy(alpha = if (isActive) 0.55f else 0.42f)

    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to OledBlack,
                0.56f to OledBlack,
                0.76f to midEmerald,
                0.92f to peakEmerald,
                0.985f to peakEmerald.copy(alpha = 0.55f),
                1.00f to Color.Transparent
            ),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

internal fun DrawScope.drawDirectionalGlow(
    glowCenter: Offset,
    radius: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                EmeraldGlow.copy(alpha = 0.42f),
                EmeraldGlowSoft.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = glowCenter,
            radius = radius * 0.52f
        ),
        radius = radius * 0.52f,
        center = glowCenter
    )
}
