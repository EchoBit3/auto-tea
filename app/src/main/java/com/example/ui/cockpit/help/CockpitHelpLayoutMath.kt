package com.example.ui.cockpit.help

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.example.model.CockpitVisibilityConfig

/**
 * Pure geometry solver that places simultaneous cockpit help tooltips without overlapping
 * controls and computes crisp vector leader line endpoints.
 */
internal fun computeTooltipRects(
    targets: List<CockpitHelpTarget>,
    targetBounds: Map<CockpitHelpTarget, Rect>,
    tooltipSizes: Map<CockpitHelpTarget, IntSize>,
    visibility: CockpitVisibilityConfig,
    containerWidthPx: Float,
    containerHeightPx: Float,
    dpToPx: (Float) -> Float
): Map<CockpitHelpTarget, Rect> {
    val result = mutableMapOf<CockpitHelpTarget, Rect>()
    val edgePad = dpToPx(4f)
    val gap = dpToPx(10f)
    val row2Offset = dpToPx(56f)

    fun placeClamped(x: Float, y: Float, size: IntSize): Rect {
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val clampedX = x.coerceIn(edgePad, (containerWidthPx - w - edgePad).coerceAtLeast(edgePad))
        val clampedY = y.coerceIn(edgePad, (containerHeightPx - h - edgePad).coerceAtLeast(edgePad))
        return Rect(clampedX, clampedY, clampedX + w, clampedY + h)
    }

    val topLeftGroup = buildList {
        if (visibility.showHazardButton) add(CockpitHelpTarget.HAZARD)
        add(CockpitHelpTarget.ULTRASONIC_TOGGLE)
        if (visibility.showCommandAndTerminal) add(CockpitHelpTarget.COMMAND_PILL)
    }

    targets.forEach { target ->
        val controlRect = targetBounds[target] ?: return@forEach
        val size = tooltipSizes[target] ?: return@forEach
        val tw = size.width.toFloat()
        val th = size.height.toFloat()

        result[target] = when (target) {
            CockpitHelpTarget.VERTICAL_JOYSTICK,
            CockpitHelpTarget.HORIZONTAL_JOYSTICK ->
                placeClamped(controlRect.center.x - tw / 2f, controlRect.center.y - th / 2f, size)

            CockpitHelpTarget.HORN ->
                placeClamped(controlRect.left - tw - dpToPx(14f), controlRect.center.y - th / 2f, size)

            CockpitHelpTarget.ULTRASONIC_HUD ->
                placeClamped(controlRect.center.x - tw / 2f, controlRect.bottom + gap, size)

            CockpitHelpTarget.TELEMETRY_DRAWER ->
                placeClamped(controlRect.center.x - tw / 2f, controlRect.top - th - gap, size)

            CockpitHelpTarget.HAZARD,
            CockpitHelpTarget.ULTRASONIC_TOGGLE,
            CockpitHelpTarget.COMMAND_PILL -> {
                val index = topLeftGroup.indexOf(target)
                when {
                    topLeftGroup.size == 1 -> placeClamped(controlRect.left, controlRect.bottom + gap, size)
                    index == 0 -> placeClamped(controlRect.left, controlRect.bottom + row2Offset, size)
                    index == 1 -> {
                        val firstCenterX = targetBounds[topLeftGroup[0]]?.center?.x ?: 0f
                        val minX = firstCenterX + dpToPx(14f)
                        placeClamped(maxOf(controlRect.left - dpToPx(4f), minX), controlRect.bottom + gap, size)
                    }
                    else -> placeClamped(controlRect.left + dpToPx(6f), controlRect.bottom + row2Offset, size)
                }
            }

            CockpitHelpTarget.SETTINGS -> {
                if (visibility.showCommandAndTerminal) {
                    val termRect = targetBounds[CockpitHelpTarget.TERMINAL]
                    val rightEdge = (termRect?.left ?: controlRect.left) - dpToPx(10f)
                    placeClamped(rightEdge - tw, controlRect.bottom + dpToPx(6f), size)
                } else {
                    placeClamped(controlRect.right - tw, controlRect.bottom + gap, size)
                }
            }

            CockpitHelpTarget.TERMINAL ->
                placeClamped(controlRect.left - tw - dpToPx(10f), controlRect.bottom - th + dpToPx(8f), size)

            CockpitHelpTarget.CONNECTION -> {
                val settingsW = tooltipSizes[CockpitHelpTarget.SETTINGS]?.width?.toFloat() ?: dpToPx(104f)
                val maxRight = if (visibility.showCommandAndTerminal) {
                    val termLeft = targetBounds[CockpitHelpTarget.TERMINAL]?.left ?: (containerWidthPx - dpToPx(56f))
                    termLeft - settingsW - dpToPx(20f)
                } else {
                    val settingsRight = targetBounds[CockpitHelpTarget.SETTINGS]?.right ?: containerWidthPx
                    settingsRight - settingsW - dpToPx(10f)
                }
                val desiredX = minOf(controlRect.center.x - tw / 2f, maxRight - tw)
                placeClamped(desiredX, controlRect.bottom + gap, size)
            }

            CockpitHelpTarget.HELP_BUTTON -> placeClamped(controlRect.left, controlRect.bottom + gap, size)
        }
    }
    return result
}

internal fun computeLeaderEndpoints(
    target: CockpitHelpTarget,
    controlRect: Rect,
    tooltipRect: Rect,
    marginPx: Float
): Pair<Offset, Offset> = when (target) {
    CockpitHelpTarget.HORN,
    CockpitHelpTarget.TERMINAL ->
        Offset(tooltipRect.right, tooltipRect.center.y) to Offset(controlRect.left - marginPx, controlRect.center.y)

    CockpitHelpTarget.TELEMETRY_DRAWER ->
        Offset(tooltipRect.center.x, tooltipRect.bottom) to Offset(controlRect.center.x, controlRect.top - marginPx)

    CockpitHelpTarget.SETTINGS -> {
        if (tooltipRect.right < controlRect.left) {
            Offset(tooltipRect.right, tooltipRect.top + tooltipRect.height * 0.35f) to
                Offset(controlRect.left - marginPx, controlRect.bottom - marginPx)
        } else {
            val anchorX = controlRect.center.x.coerceIn(tooltipRect.left + marginPx, tooltipRect.right - marginPx)
            Offset(anchorX, tooltipRect.top) to Offset(controlRect.center.x, controlRect.bottom + marginPx)
        }
    }

    else -> {
        val anchorX = controlRect.center.x.coerceIn(
            tooltipRect.left + marginPx * 2f,
            tooltipRect.right - marginPx * 2f
        )
        Offset(anchorX, tooltipRect.top) to Offset(controlRect.center.x, controlRect.bottom + marginPx)
    }
}
