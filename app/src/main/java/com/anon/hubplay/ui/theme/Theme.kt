package com.anon.hubplay.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HubBackground = Color(0xFF0B0F14)
val HubSurface = Color(0xFF131A22)
val HubSurfaceVariant = Color(0xFF1C2632)
val HubPrimary = Color(0xFFFFC857)
val HubOnPrimary = Color(0xFF1B1300)
val HubSecondary = Color(0xFF7FD1FF)
val HubTertiary = Color(0xFFFF8FA3)
val HubText = Color(0xFFE9EEF5)
val HubTextMuted = Color(0xFF93A1B5)
val HubDanger = Color(0xFFFF6B6B)

private val HubDarkColors = darkColorScheme(
    primary = HubPrimary,
    onPrimary = HubOnPrimary,
    primaryContainer = Color(0xFF4A3800),
    onPrimaryContainer = Color(0xFFFFE2A1),
    secondary = HubSecondary,
    onSecondary = Color(0xFF002033),
    secondaryContainer = Color(0xFF12384D),
    onSecondaryContainer = Color(0xFFBDE6FF),
    tertiary = HubTertiary,
    onTertiary = Color(0xFF3D0A17),
    tertiaryContainer = Color(0xFF5A1C2B),
    onTertiaryContainer = Color(0xFFFFD9DF),
    background = HubBackground,
    onBackground = HubText,
    surface = HubSurface,
    onSurface = HubText,
    surfaceVariant = HubSurfaceVariant,
    onSurfaceVariant = HubTextMuted,
    outline = Color(0xFF3A4656),
    outlineVariant = Color(0xFF27313D),
    error = HubDanger,
    onError = Color(0xFF2B0000),
    surfaceContainer = HubSurface,
    surfaceContainerHigh = Color(0xFF18212B),
    surfaceContainerHighest = Color(0xFF1E2935)
)

@Composable
fun HubPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HubDarkColors,
        typography = Typography(),
        content = content
    )
}
