package io.github.fossile.clock.ui.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.fossile.clock.R
import io.github.fossile.clock.data.prefs.ThemeMode
import io.github.fossile.clock.ui.components.TabLayout
import io.github.fossile.clock.ui.components.TabSpacing
import io.github.fossile.clock.ui.rememberAppContainer
import io.github.fossile.clock.ui.theme.LocalAppPreferences
import java.io.IOException
import kotlinx.coroutines.launch

private enum class PreferenceDialog { Theme, TimeFormat }

@Composable
internal fun SettingsScreen() {
    val repository = rememberAppContainer().settingsRepository
    val preferences = LocalAppPreferences.current
    val scope = rememberCoroutineScope()
    var dialog by rememberSaveable { mutableStateOf<PreferenceDialog?>(null) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    val dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun save(write: suspend () -> Unit) {
        scope.launch {
            try {
                write()
                saveFailed = false
            } catch (_: IOException) {
                saveFailed = true
            }
        }
    }

    TabLayout {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = TabSpacing.Margin)) {
            SettingsSection(R.string.settings_appearance)
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_theme)) },
                supportingContent = { Text(themeLabel(preferences.themeMode)) },
                modifier = Modifier.clickable { dialog = PreferenceDialog.Theme },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_dynamic_color)) },
                supportingContent = {
                    Text(
                        stringResource(
                            if (dynamicColorAvailable) R.string.settings_dynamic_color_description
                            else R.string.settings_dynamic_color_unavailable,
                        ),
                    )
                },
                trailingContent = {
                    Switch(
                        checked = dynamicColorAvailable && preferences.dynamicColor,
                        onCheckedChange = null,
                        enabled = dynamicColorAvailable,
                    )
                },
                modifier = if (dynamicColorAvailable) {
                    Modifier.toggleable(preferences.dynamicColor, role = Role.Switch) { enabled ->
                        save { repository.setDynamicColor(enabled) }
                    }
                } else Modifier,
            )
            SettingsSection(R.string.settings_time)
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_time_format)) },
                supportingContent = { Text(timeFormatLabel(preferences.use24HourFormat)) },
                modifier = Modifier.clickable { dialog = PreferenceDialog.TimeFormat },
            )
            if (saveFailed) {
                Text(
                    stringResource(R.string.settings_save_failed),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(TabSpacing.Margin),
                )
            }
        }
    }

    when (dialog) {
        PreferenceDialog.Theme -> SettingsChoices(
            title = stringResource(R.string.settings_theme),
            choices = ThemeMode.entries.map { it to themeLabel(it) },
            selected = preferences.themeMode,
            onDismiss = { dialog = null },
            onSelect = { mode -> save { repository.setThemeMode(mode) } },
        )
        PreferenceDialog.TimeFormat -> SettingsChoices(
            title = stringResource(R.string.settings_time_format),
            choices = listOf(null, false, true).map { it to timeFormatLabel(it) },
            selected = preferences.use24HourFormat,
            onDismiss = { dialog = null },
            onSelect = { use24Hour -> save { repository.setUse24HourFormat(use24Hour) } },
        )
        null -> Unit
    }
}

@Composable
private fun SettingsSection(titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = TabSpacing.Margin, vertical = TabSpacing.Gap),
    )
}

@Composable
private fun themeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.System -> R.string.settings_system
        ThemeMode.Light -> R.string.settings_light
        ThemeMode.Dark -> R.string.settings_dark
    },
)

@Composable
private fun timeFormatLabel(use24Hour: Boolean?): String = stringResource(
    when (use24Hour) {
        null -> R.string.settings_system
        false -> R.string.settings_12_hour
        true -> R.string.settings_24_hour
    },
)

@Composable
private fun <T> SettingsChoices(
    title: String,
    choices: List<Pair<T, String>>,
    selected: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                choices.forEach { (value, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                            selected = selected == value,
                            role = Role.RadioButton,
                            onClick = {
                                onSelect(value)
                                onDismiss()
                            },
                        ),
                        horizontalArrangement = Arrangement.spacedBy(TabSpacing.Gap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == value, onClick = null)
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
