package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SafetyColors(
    val emergencyRed: Color = EmergencyRed,
    val emergencyRedContainer: Color = EmergencyRedContainer,
    val onEmergencyRedContainer: Color = OnEmergencyRedContainer,
    val connectedGreen: Color = ConnectedGreen,
    val connectedGreenContainer: Color = ConnectedGreenContainer,
    val onConnectedGreenContainer: Color = OnConnectedGreenContainer,
    val warningOrange: Color = WarningOrange,
    val warningOrangeContainer: Color = WarningOrangeContainer,
    val onWarningOrangeContainer: Color = OnWarningOrangeContainer,
    val navyHeroContainer: Color = NavyPrimary,
    val onNavyHeroContainer: Color = CrispWhite
)

val LocalSafetyColors = staticCompositionLocalOf { SafetyColors() }

private val FallDetectionLightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = CrispWhite,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = NavySecondary,
    onSecondary = CrispWhite,
    secondaryContainer = SurfaceMuted,
    onSecondaryContainer = TextPrimary,
    tertiary = NavyTertiary,
    onTertiary = CrispWhite,
    background = CanvasBackground,
    onBackground = TextPrimary,
    surface = CrispWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderHairline,
    error = EmergencyRed,
    onError = CrispWhite,
    errorContainer = EmergencyRedContainer,
    onErrorContainer = OnEmergencyRedContainer
)

val MaterialTheme.safetyColors: SafetyColors
    @Composable
    @ReadOnlyComposable
    get() = LocalSafetyColors.current

@Composable
fun FallDetectionTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSafetyColors provides SafetyColors()) {
        MaterialTheme(
            colorScheme = FallDetectionLightColorScheme,
            typography = Typography,
            content = content
        )
    }
}
