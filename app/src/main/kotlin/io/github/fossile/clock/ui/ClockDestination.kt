package io.github.fossile.clock.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.fossile.clock.R

/**
 * Tabs within the home destination.
 */
enum class ClockDestination(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    Clock(R.string.tab_clock, R.drawable.ic_tab_clock),
    Alarm(R.string.tab_alarm, R.drawable.ic_tab_alarm),
    Timer(R.string.tab_timer, R.drawable.ic_tab_timer),
    Stopwatch(R.string.tab_stopwatch, R.drawable.ic_tab_stopwatch),
}
