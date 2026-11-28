package io.github.fossile.clock.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.fossile.clock.R

/**
 * Top-level destinations shown in the bottom navigation bar.
 */
enum class ClockDestination(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    Clock("clock", R.string.tab_clock, R.drawable.ic_tab_clock),
    Alarm("alarm", R.string.tab_alarm, R.drawable.ic_tab_alarm),
    Timer("timer", R.string.tab_timer, R.drawable.ic_tab_timer),
    Stopwatch("stopwatch", R.string.tab_stopwatch, R.drawable.ic_tab_stopwatch),
}