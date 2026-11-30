package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RoverDarkColorScheme = darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = MintTelemetry,
    secondary = MintTelemetry,
    onSecondary = OnMint,
    secondaryContainer = MintContainer,
    onSecondaryContainer = MintTelemetry,
    tertiary = SignalConnected,
    onTertiary = OnSignalConnected,
    tertiaryContainer = SignalConnectedContainer,
    onTertiaryContainer = SignalConnected,
    error = CoralAlert,
    onError = OnCoralAlert,
    errorContainer = CoralAlertContainer,
    onErrorContainer = CoralAlert,
    background = OledBlack,
    onBackground = PureWhite,
    surface = DeepEmeraldSurface,
    onSurface = PureWhite,
    surfaceVariant = EmeraldPillSurface,
    onSurfaceVariant = SoftMintText,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = DeepEmeraldSurface,
    surfaceContainer = EmeraldPillSurface,
    surfaceContainerHigh = EmeraldPillElevated,
    surfaceContainerHighest = EmeraldOutlineSubtle,
    outline = EmeraldOutline,
    outlineVariant = EmeraldOutlineSubtle
)

private val RoverLightColorScheme = lightColorScheme(
    primary = LightEmeraldPrimary,
    onPrimary = PureWhite,
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = DeepForestInk,
    secondary = LightEmeraldPrimary,
    onSecondary = PureWhite,
    secondaryContainer = LightMintContainer,
    onSecondaryContainer = DeepForestInk,
    tertiary = LightEmeraldPrimary,
    onTertiary = PureWhite,
    tertiaryContainer = LightEmeraldContainer,
    onTertiaryContainer = DeepForestInk,
    error = CoralAlert,
    onError = OnCoralAlert,
    errorContainer = CoralAlertContainer,
    onErrorContainer = PureWhite,
    background = LightMintBackground,
    onBackground = DeepForestInk,
    surface = LightMintSurface,
    onSurface = DeepForestInk,
    surfaceVariant = LightMintContainer,
    onSurfaceVariant = SoftForestInk,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = LightMintBackground,
    surfaceContainer = LightMintContainer,
    surfaceContainerHigh = LightMintElevated,
    surfaceContainerHighest = LightEmeraldOutlineSubtle,
    outline = LightEmeraldOutline,
    outlineVariant = LightEmeraldOutlineSubtle
)

val RoverShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RoverLinkTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) RoverDarkColorScheme else RoverLightColorScheme,
        typography = RoverTypography,
        shapes = RoverShapes,
        content = content
    )
}

