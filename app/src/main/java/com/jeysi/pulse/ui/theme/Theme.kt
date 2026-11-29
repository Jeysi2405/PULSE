package com.yourpackage.pulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.jeysi.pulse.ui.theme.Typography

private val PulseColorScheme = lightColorScheme(
    primary = PulsePink,
    onPrimary = SurfaceWhite,
    background = BlushBackground,
    onBackground = InkBlack,
    surface = SurfaceWhite,
    onSurface = InkBlack,
    surfaceVariant = SoftGray,
    onSurfaceVariant = MutedGray,
)

@Composable
fun PULSETheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PulseColorScheme,
        typography = Typography,
        content = content
    )
}