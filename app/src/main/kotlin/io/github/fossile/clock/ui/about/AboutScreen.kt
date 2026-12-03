package io.github.fossile.clock.ui.about

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import io.github.fossile.clock.BuildConfig
import io.github.fossile.clock.R
import io.github.fossile.clock.ui.components.SettingsSection
import io.github.fossile.clock.ui.components.TabLayout
import io.github.fossile.clock.ui.components.TabSpacing

private const val RELEASES_URL = "https://github.com/ypxcs/fossile-clock/releases"

@Composable
internal fun AboutScreen() {
    val context = LocalContext.current
    var noBrowser by remember { mutableStateOf(false) }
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
            ListItem(
                headlineContent = { Text(stringResource(R.string.about_check_for_updates)) },
                supportingContent = { Text(stringResource(R.string.about_opens_in_browser)) },
                modifier = Modifier.clickable {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, RELEASES_URL.toUri()))
                        noBrowser = false
                    } catch (_: ActivityNotFoundException) {
                        noBrowser = true
                    }
                },
            )
            if (noBrowser) {
                Text(
                    text = stringResource(R.string.about_no_browser),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(TabSpacing.Margin),
                )
            }
            SettingsSection(R.string.about_privacy_title)
            ListItem(
                headlineContent = { Text(stringResource(R.string.about_offline_title)) },
                supportingContent = { Text(stringResource(R.string.about_privacy_description)) },
            )
        }
    }
}
