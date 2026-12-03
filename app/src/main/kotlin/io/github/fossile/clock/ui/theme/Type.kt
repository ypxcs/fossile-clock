package io.github.fossile.clock.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle

internal val Typography = Typography()

internal val Typography.tabReadout: TextStyle
    get() = displayLarge.copy(fontFeatureSettings = "tnum")

internal val Typography.tabTime: TextStyle
    get() = headlineMedium.copy(fontFeatureSettings = "tnum")
