package io.github.fossile.clock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.fossile.clock.ui.FossileClockApp
import io.github.fossile.clock.ui.NotificationPermissionEffect
import io.github.fossile.clock.ui.theme.FossileClockTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FossileClockTheme {
                NotificationPermissionEffect()
                FossileClockApp()
            }
        }
    }
}