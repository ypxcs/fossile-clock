package io.github.fossile.clock.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.fossile.clock.ClockApplication
import io.github.fossile.clock.di.AppContainer

/** Resolves the process-wide [AppContainer] from whichever Activity is hosting the UI. */
@Composable
fun rememberAppContainer(): AppContainer {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as ClockApplication).container
    }
}
