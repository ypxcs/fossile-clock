package io.github.fossile.clock.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.fossile.clock.R

@Composable
fun ClockScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.tab_clock),
        description = stringResource(R.string.placeholder_clock),
        iconRes = R.drawable.ic_tab_clock,
        modifier = modifier,
    )
}