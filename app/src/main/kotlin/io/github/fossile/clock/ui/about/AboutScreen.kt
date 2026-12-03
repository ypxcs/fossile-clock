package io.github.fossile.clock.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.fossile.clock.BuildConfig
import io.github.fossile.clock.R
import io.github.fossile.clock.ui.components.SettingsSection
import io.github.fossile.clock.ui.components.TabLayout
import io.github.fossile.clock.ui.components.TabSpacing

@Composable
internal fun AboutScreen() {
    TabLayout {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = TabSpacing.Margin),
        ) {
            SettingsSection(R.string.about_app_information)
            ListItem(headlineContent = { Text(stringResource(R.string.app_name)) })
            ListItem(
                headlineContent = { Text(stringResource(R.string.about_version)) },
                supportingContent = { Text(BuildConfig.VERSION_NAME) },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.about_license_title)) },
                supportingContent = { Text(stringResource(R.string.about_license)) },
            )
            SettingsSection(R.string.about_privacy_title)
            ListItem(
                headlineContent = { Text(stringResource(R.string.about_offline_title)) },
                supportingContent = { Text(stringResource(R.string.about_privacy_description)) },
            )
        }
    }
}
