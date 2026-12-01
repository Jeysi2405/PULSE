package com.yourpackage.pulse.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.jeysi.pulse.ui.theme.Typography

private val PulseLightColorScheme = lightColorScheme(
    primary = PulsePink,
    onPrimary = SurfaceWhite,
    background = BlushBackground,
    onBackground = InkBlack,
    surface = SurfaceWhite,
    onSurface = InkBlack,
    surfaceVariant = WarmBlushSurfaceVariant,
    onSurfaceVariant = MutedGray,
    outlineVariant = WarmBlushOutlineVariant,
)

private val PulseDarkColorScheme = darkColorScheme(
    primary = PulsePink,
    onPrimary = OffWhite,
    background = DarkBackground,
    onBackground = OffWhite,
    surface = DarkSurface,
    onSurface = OffWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedGray,
    outlineVariant = DarkOutlineVariant,
)

@Composable
fun PULSETheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PulseDarkColorScheme else PulseLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
