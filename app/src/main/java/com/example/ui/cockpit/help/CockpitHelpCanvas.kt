package com.example.ui.cockpit.help

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.CommandMap
import kotlin.math.abs

/**
 * Renders spotlight highlight rings around each annotated control and vector leader lines
 * connecting each control to its anchored tooltip bubble.
 */
@Composable
internal fun CockpitHelpSpotlightCanvas(
    annotatedTargets: List<CockpitHelpTarget>,
    targetBounds: Map<CockpitHelpTarget, Rect>,
    tooltipRects: Map<CockpitHelpTarget, Rect>,
    commandMap: CommandMap,
    selectedTarget: CockpitHelpTarget?,
    primaryColor: Color,
    secondaryColor: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val thinStroke = 1.5.dp.toPx()
        val selectedStroke = 2.5.dp.toPx()
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
        val cornerRadiusPx = 16.dp.toPx()
        val dotRadiusPx = 3.dp.toPx()
        val pad = 3.dp.toPx()

        annotatedTargets.forEach { target ->
            val rect = targetBounds[target] ?: return@forEach
            val copy = helpCopyFor(target, commandMap)
            val isSelected = selectedTarget == target
            val ringColor = if (isSelected) primaryColor else primaryColor.copy(alpha = 0.58f)
            val strokeWidth = if (isSelected) selectedStroke else thinStroke

            if (copy.isCircularControl) {
                val radius = (minOf(rect.width, rect.height) / 2f) + pad
                if (isSelected) drawCircle(primaryColor.copy(alpha = 0.14f), radius, rect.center)
                drawCircle(ringColor, radius, rect.center, style = Stroke(width = strokeWidth))
            } else {
                val topLeft = Offset(rect.left - pad, rect.top - pad)
                val expanded = Size(rect.width + pad * 2f, rect.height + pad * 2f)
                if (isSelected) {
                    drawRoundRect(primaryColor.copy(alpha = 0.14f), topLeft, expanded, CornerRadius(cornerRadiusPx))
                }
                drawRoundRect(ringColor, topLeft, expanded, CornerRadius(cornerRadiusPx), Stroke(width = strokeWidth))
            }

            if (!copy.overlaysControlCenter) {
                val tRect = tooltipRects[target] ?: return@forEach
                val (start, end) = computeLeaderEndpoints(target, rect, tRect, pad)
                val lineColor = if (isSelected) primaryColor else secondaryColor.copy(alpha = 0.72f)
                val lineWidth = if (isSelected) 2.dp.toPx() else 1.25.dp.toPx()

                if (abs(start.x - end.x) > 6.dp.toPx() && abs(start.y - end.y) > 6.dp.toPx()) {
                    val path = Path().apply {
                        val midY = (start.y + end.y) / 2f
                        moveTo(start.x, start.y)
                        lineTo(start.x, midY)
                        lineTo(end.x, midY)
                        lineTo(end.x, end.y)
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(lineWidth, cap = StrokeCap.Round, pathEffect = if (isSelected) null else dashEffect)
                    )
                } else {
                    drawLine(lineColor, start, end, lineWidth, StrokeCap.Round)
                }
                drawCircle(lineColor, dotRadiusPx, end)
            }
        }
    }
}
