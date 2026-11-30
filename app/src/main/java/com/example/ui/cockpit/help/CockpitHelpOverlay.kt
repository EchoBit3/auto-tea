package com.example.ui.cockpit.help

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.CockpitVisibilityConfig
import com.example.model.CommandMap
import kotlin.math.roundToInt

/**
 * Full-screen interactive Help Overlay showing simultaneous explanatory tooltips anchored to every
 * visible essential control on the cockpit, with spotlight highlights and vector leader lines.
 */
@Composable
fun CockpitHelpOverlay(
    targetBounds: Map<CockpitHelpTarget, Rect>,
    visibility: CockpitVisibilityConfig,
    commandMap: CommandMap,
    selectedTarget: CockpitHelpTarget?,
    onSelectTarget: (CockpitHelpTarget?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val tooltipSizes = remember { mutableStateMapOf<CockpitHelpTarget, IntSize>() }

    val annotatedTargets = remember(visibility) {
        buildList {
            if (visibility.showHazardButton) add(CockpitHelpTarget.HAZARD)
            add(CockpitHelpTarget.ULTRASONIC_TOGGLE)
            if (visibility.showCommandAndTerminal) add(CockpitHelpTarget.COMMAND_PILL)
            if (visibility.showUltrasonicHud) add(CockpitHelpTarget.ULTRASONIC_HUD)
            add(CockpitHelpTarget.CONNECTION)
            add(CockpitHelpTarget.SETTINGS)
            if (visibility.showCommandAndTerminal) add(CockpitHelpTarget.TERMINAL)
            add(CockpitHelpTarget.VERTICAL_JOYSTICK)
            add(CockpitHelpTarget.HORIZONTAL_JOYSTICK)
            add(CockpitHelpTarget.HORN)
            add(CockpitHelpTarget.TELEMETRY_DRAWER)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("help_overlay_root")
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }

        val tooltipRects = remember(
            targetBounds.toMap(),
            tooltipSizes.toMap(),
            visibility,
            containerWidthPx,
            containerHeightPx
        ) {
            computeTooltipRects(
                targets = annotatedTargets,
                targetBounds = targetBounds,
                tooltipSizes = tooltipSizes,
                visibility = visibility,
                containerWidthPx = containerWidthPx,
                containerHeightPx = containerHeightPx,
                dpToPx = { with(density) { it.dp.toPx() } }
            )
        }

        CockpitHelpSpotlightCanvas(
            annotatedTargets = annotatedTargets,
            targetBounds = targetBounds,
            tooltipRects = tooltipRects,
            commandMap = commandMap,
            selectedTarget = selectedTarget,
            primaryColor = MaterialTheme.colorScheme.primary,
            secondaryColor = MaterialTheme.colorScheme.secondary
        )

        annotatedTargets.forEach { target ->
            val rect = targetBounds[target] ?: return@forEach
            Box(
                modifier = Modifier
                    .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                    .size(with(density) { rect.width.toDp() }, with(density) { rect.height.toDp() })
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        onSelectTarget(if (selectedTarget == target) null else target)
                    }
            )
        }

        annotatedTargets.forEach { target ->
            val copy = helpCopyFor(target, commandMap)
            val placed = tooltipRects[target]
            val offset = placed?.let { IntOffset(it.left.roundToInt(), it.top.roundToInt()) } ?: IntOffset(-10_000, -10_000)

            HelpTooltipBubble(
                title = copy.shortTitle,
                caption = copy.shortCaption,
                selected = selectedTarget == target,
                compact = !copy.overlaysControlCenter,
                onClick = { onSelectTarget(if (selectedTarget == target) null else target) },
                modifier = Modifier
                    .offset { offset }
                    .onSizeChanged { if (tooltipSizes[target] != it) tooltipSizes[target] = it }
                    .testTag("help_tooltip_${target.name.lowercase()}")
            )
        }

        Box(modifier = Modifier.align(Alignment.Center).padding(top = 24.dp, bottom = 26.dp)) {
            AnimatedContent(
                targetState = selectedTarget,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "helpCenterDetail"
            ) { currentTarget ->
                if (currentTarget == null) {
                    HelpOverviewPill(onDismiss = onDismiss)
                } else {
                    HelpDetailCard(
                        copy = helpCopyFor(currentTarget, commandMap),
                        onBackToOverview = { onSelectTarget(null) },
                        onDismiss = onDismiss
                    )
                }
            }
        }

        targetBounds[CockpitHelpTarget.HELP_BUTTON]?.let { helpRect ->
            Surface(
                onClick = onDismiss,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .offset { IntOffset(helpRect.left.roundToInt(), helpRect.top.roundToInt()) }
                    .size(48.dp)
                    .semantics { contentDescription = "Cerrar modo ayuda" }
                    .testTag("help_overlay_toggle_close")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}
