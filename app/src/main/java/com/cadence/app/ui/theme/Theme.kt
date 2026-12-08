package com.cadence.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Carbon & Pale Sage-Mint Architectural Bento Palette
val CarbonBg = Color(0xFF0C0E0D)
val CardDark = Color(0xFF131614)
val CardDarkElevated = Color(0xFF1A1E1B)
val CardBorder = Color(0xFF252A26)
val PillBorder = Color(0xFF3A423C)

val SageSurface = Color(0xFFDCE7DC)
val SageBright = Color(0xFFE6F0E6)
val SageMid = Color(0xFF9FB3A1)
val InkOnSage = Color(0xFF101311)
val MutedOnSage = Color(0xFF4B564D)

val TextLight = Color(0xFFF1F5F1)
val TextMuted = Color(0xFF838D85)
val BarInactive = Color(0xFF262C28)
val WarmAlert = Color(0xFFE5C07B)

private val CadenceColorScheme = darkColorScheme(
    primary = SageSurface,
    onPrimary = InkOnSage,
    primaryContainer = CardDarkElevated,
    onPrimaryContainer = SageBright,
    secondary = SageMid,
    onSecondary = InkOnSage,
    background = CarbonBg,
    onBackground = TextLight,
    surface = CardDark,
    onSurface = TextLight,
    surfaceVariant = CardDarkElevated,
    onSurfaceVariant = TextMuted,
    outline = CardBorder
)

@Composable
fun CadenceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CadenceColorScheme,
        content = content
    )
}
