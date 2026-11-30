package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Crisp bespoke OLED hardware icons tailored strictly to the vehicle's actual hardware:
 * dual front ultrasonic sensors, horn, connection plug, and staggered menu.
 */

@Composable
fun UltrasonicWavesIcon(
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)

        // Two small front ultrasonic transducer emitters at the bottom
        drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.34f, h * 0.78f))
        drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.66f, h * 0.78f))

        // Inner ultrasonic arc
        drawArc(
            color = tint,
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.34f),
            size = Size(w * 0.52f, h * 0.52f),
            style = stroke
        )
        // Outer ultrasonic arc
        drawArc(
            color = tint,
            startAngle = -142f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = Size(w * 0.84f, h * 0.84f),
            style = stroke
        )
    }
}

@Composable
fun HornMegaphoneIcon(
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val hornPath = Path().apply {
            moveTo(w * 0.42f, h * 0.32f)
            lineTo(w * 0.76f, h * 0.68f)
            lineTo(w * 0.66f, h * 0.78f)
            lineTo(w * 0.30f, h * 0.54f)
            close()
        }
        drawPath(hornPath, color = tint)
        drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.74f, h * 0.74f))
        val rayStroke = 1.7.dp.toPx()
        drawLine(tint, Offset(w * 0.18f, h * 0.38f), Offset(w * 0.30f, h * 0.42f), rayStroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.24f, h * 0.22f), Offset(w * 0.35f, h * 0.32f), rayStroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.42f, h * 0.14f), Offset(w * 0.45f, h * 0.26f), rayStroke, StrokeCap.Round)
    }
}

@Composable
fun StaggeredMenuIcon(
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.3.dp.toPx()
        drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.66f, h * 0.50f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.46f, h * 0.72f), stroke, StrokeCap.Round)
    }
}

@Composable
fun DiagonalPlugIcon(
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        rotate(degrees = 45f, pivot = Offset(w / 2f, h / 2f)) {
            val stroke = 2.dp.toPx()
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.34f, h * 0.20f),
                size = Size(w * 0.32f, h * 0.22f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawLine(tint, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.42f, h * 0.56f), stroke, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.58f, h * 0.56f), stroke, StrokeCap.Round)
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.34f, h * 0.58f),
                size = Size(w * 0.32f, h * 0.20f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawLine(tint, Offset(w * 0.50f, h * 0.06f), Offset(w * 0.50f, h * 0.20f), stroke, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.50f, h * 0.78f), Offset(w * 0.50f, h * 0.94f), stroke, StrokeCap.Round)
        }
    }
}
