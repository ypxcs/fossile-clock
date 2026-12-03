package io.github.fossile.clock.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.fossile.clock.BuildConfig
import io.github.fossile.clock.R
import io.github.fossile.clock.ui.components.TabLayout
import io.github.fossile.clock.ui.components.TabSpacing

@Composable
internal fun AboutScreen() {
    TabLayout {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TabSpacing.Margin),
            verticalArrangement = Arrangement.spacedBy(TabSpacing.Section),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(TabSpacing.Gap)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))
                Text(stringResource(R.string.about_license))
            }
            Column(verticalArrangement = Arrangement.spacedBy(TabSpacing.Gap)) {
                Text(stringResource(R.string.about_privacy_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.about_privacy_description))
            }
        }
    }
}
