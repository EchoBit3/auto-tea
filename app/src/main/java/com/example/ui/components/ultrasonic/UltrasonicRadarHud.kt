package com.example.ui.components.ultrasonic

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.UltrasonicState

/**
 * Compact OLED dual front ultrasonic proximity monitor (Front-Left & Front-Right).
 * Displays real hardware distance readings in cm without simulated placeholder values.
 */
@Composable
fun UltrasonicRadarHud(
    ultrasonicState: UltrasonicState,
    isInspected: Boolean,
    isHelpMode: Boolean,
    onInspectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            isInspected -> MaterialTheme.colorScheme.primary
            isHelpMode -> MaterialTheme.colorScheme.outline
            UltrasonicProximityMath.hasCloseObstacle(ultrasonicState) ->
                MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "ultrasonicBorder"
    )

    val leftText = UltrasonicProximityMath.formatDistance(
        ultrasonicState.frontLeftCm,
        ultrasonicState.sensorsEnabled
    )
    val rightText = UltrasonicProximityMath.formatDistance(
        ultrasonicState.frontRightCm,
        ultrasonicState.sensorsEnabled
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (isInspected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (isHelpMode) Modifier.clickable(onClick = onInspectClick) else Modifier)
            .semantics {
                contentDescription =
                    "Sensores ultrasónicos frontales: izquierdo $leftText, derecho $rightText"
            }
            .testTag("ultrasonic_radar_hud")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UltrasonicSensorSide(
                label = "US IZQ",
                distanceCm = ultrasonicState.frontLeftCm,
                enabled = ultrasonicState.sensorsEnabled,
                isLeftSide = true
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (ultrasonicState.sensorsEnabled) "FRONT" else "OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ultrasonicState.sensorsEnabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                    }
                )
            }

            UltrasonicSensorSide(
                label = "US DER",
                distanceCm = ultrasonicState.frontRightCm,
                enabled = ultrasonicState.sensorsEnabled,
                isLeftSide = false
            )
        }
    }
}

@Composable
private fun UltrasonicSensorSide(
    label: String,
    distanceCm: Int?,
    enabled: Boolean,
    isLeftSide: Boolean
) {
    val activeColor = UltrasonicProximityMath.proximityColor(distanceCm, enabled)
    val inactiveArcColor = MaterialTheme.colorScheme.outlineVariant
    val litLevels = UltrasonicProximityMath.arcLevels(distanceCm, enabled)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isLeftSide) {
            ProximityArcsGraphic(litLevels, activeColor, inactiveArcColor, isLeftSide = true)
        }
        Column(horizontalAlignment = if (isLeftSide) Alignment.Start else Alignment.End) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = UltrasonicProximityMath.formatDistance(distanceCm, enabled),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = activeColor
            )
        }
        if (!isLeftSide) {
            ProximityArcsGraphic(litLevels, activeColor, inactiveArcColor, isLeftSide = false)
        }
    }
}

@Composable
private fun ProximityArcsGraphic(
    litLevels: Int,
    activeColor: Color,
    inactiveColor: Color,
    isLeftSide: Boolean
) {
    Canvas(modifier = Modifier.size(width = 24.dp, height = 26.dp)) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        val startAngle = if (isLeftSide) 140f else -40f
        val radii = listOf(size.width * 0.85f, size.width * 0.58f, size.width * 0.32f)
        val originX = if (isLeftSide) size.width * 0.92f else size.width * 0.08f
        val originY = size.height * 0.5f

        radii.forEachIndexed { index, r ->
            drawArc(
                color = if (litLevels >= index + 1) activeColor else inactiveColor,
                startAngle = startAngle,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = Offset(originX - r, originY - r),
                size = Size(r * 2f, r * 2f),
                style = stroke
            )
        }
    }
}
