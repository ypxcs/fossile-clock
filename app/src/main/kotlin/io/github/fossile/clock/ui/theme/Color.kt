package io.github.fossile.clock.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Fallback palette for devices without dynamic color (Android 11 and older).
internal val LightColors = lightColorScheme(
    primary = Color(0xFF4A5B90),
    secondary = Color(0xFF5B5D72),
    tertiary = Color(0xFF77536D),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFB3C5FF),
    secondary = Color(0xFFC4C5DD),
    tertiary = Color(0xFFE6BAD8),
)