package com.yourpackage.pulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.jeysi.pulse.ui.theme.Typography

private val PulseDarkColorScheme = darkColorScheme(
    primary = PulsePink,
    onPrimary = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outlineVariant = GlassBorder,
)

@Composable
fun PULSETheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PulseDarkColorScheme,
        typography = Typography,
        content = content
    )
}
