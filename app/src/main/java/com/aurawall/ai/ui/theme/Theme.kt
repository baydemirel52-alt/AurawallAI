package com.aurawall.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF09090F)
val SurfaceDark = Color(0xFF13131F)
val SurfaceElevated = Color(0xFF1C1C2E)
val AuraPurple = Color(0xFFA78BFA)
val AuraCyan = Color(0xFF38BDF8)
val AuraPink = Color(0xFFF472B6)
val AuraGreen = Color(0xFF34D399)
val TextPrimary = Color(0xFFF3F4F8)
val TextSecondary = Color(0xFF9CA3AF)
val DangerRed = Color(0xFFF87171)

private val AuraDarkColorScheme = darkColorScheme(
    primary = AuraPurple,
    onPrimary = Color(0xFF120B29),
    primaryContainer = Color(0xFF2D1F5E),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = AuraCyan,
    onSecondary = Color(0xFF051E2E),
    secondaryContainer = Color(0xFF12344D),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = AuraPink,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF2E2E48),
    error = DangerRed,
    onError = Color(0xFF2A0909)
)

@Composable
fun AuraWallTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AuraDarkColorScheme,
        content = content
    )
}
