package io.github.fossile.clock.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.fossile.clock.R

@Composable
fun TimerScreen(modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.tab_timer),
        description = stringResource(R.string.placeholder_timer),
        iconRes = R.drawable.ic_tab_timer,
        modifier = modifier,
    )
}