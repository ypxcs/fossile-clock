package io.github.fossile.clock.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.fossile.clock.data.prefs.AppPreferences
import io.github.fossile.clock.data.prefs.ThemeMode
import io.github.fossile.clock.ui.rememberAppContainer

internal val LocalAppPreferences = staticCompositionLocalOf { AppPreferences() }

@Composable
fun FossileClockTheme(content: @Composable () -> Unit) {
    val repository = rememberAppContainer().settingsRepository
    val preferences by repository.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
    val darkTheme = when (preferences.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val context = LocalContext.current
    val colorScheme = when {
        preferences.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (context is Activity && !view.isInEditMode) {
        SideEffect {
            WindowCompat.getInsetsController(context.window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalAppPreferences provides preferences) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
    }
}
