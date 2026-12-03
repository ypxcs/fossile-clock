package io.github.fossile.clock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.fossile.clock.R
import io.github.fossile.clock.ui.about.AboutScreen
import io.github.fossile.clock.ui.alarm.AlarmEditRoute
import io.github.fossile.clock.ui.alarm.AlarmListRoute
import io.github.fossile.clock.ui.screens.ClockScreen
import io.github.fossile.clock.ui.screens.StopwatchScreen
import io.github.fossile.clock.ui.settings.SettingsScreen
import io.github.fossile.clock.ui.timer.TimerRoute

private const val ARG_ALARM_ID = "alarmId"
internal const val HOME_ROUTE = "home"
private const val ALARM_EDIT_ROUTE = "alarm_edit"
private const val ALARM_EDIT_ROUTE_PATTERN = "$ALARM_EDIT_ROUTE?$ARG_ALARM_ID={$ARG_ALARM_ID}"
private const val SETTINGS_ROUTE = "settings"
private const val ABOUT_ROUTE = "about"

@Composable
fun FossileClockApp() {
    // A task restored after an upgrade may still contain the old per-tab navigation stack.
    val navController = key(HOME_ROUTE) { rememberNavController() }
    NavHost(
        navController = navController,
        startDestination = HOME_ROUTE,
        modifier = Modifier.fillMaxSize(),
    ) {
        fossileDestinations(navController)
    }
}

internal fun NavGraphBuilder.fossileDestinations(navController: NavController) {
    val goBack: () -> Unit = { navController.popBackStack() }
    composable(HOME_ROUTE) {
        ClockHome(
            onSettings = { navController.navigate(SETTINGS_ROUTE) { launchSingleTop = true } },
            onAbout = { navController.navigate(ABOUT_ROUTE) { launchSingleTop = true } },
            onAddAlarm = { navController.navigate(ALARM_EDIT_ROUTE) { launchSingleTop = true } },
            onEditAlarm = { id ->
                navController.navigate("$ALARM_EDIT_ROUTE?$ARG_ALARM_ID=$id") { launchSingleTop = true }
            },
        )
    }
    composable(SETTINGS_ROUTE) {
        DetailPage(stringResource(R.string.settings_title), goBack) { SettingsScreen() }
    }
    composable(ABOUT_ROUTE) {
        DetailPage(stringResource(R.string.about_title), goBack) { AboutScreen() }
    }
    composable(
        route = ALARM_EDIT_ROUTE_PATTERN,
        arguments = listOf(
            navArgument(ARG_ALARM_ID) {
                type = NavType.LongType
                defaultValue = 0L
            },
        ),
    ) { entry ->
        AlarmEditRoute(
            alarmId = entry.arguments?.getLong(ARG_ALARM_ID) ?: 0L,
            onDone = goBack,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClockHome(
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onAddAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(ClockDestination.Clock) }
    var showCityPicker by rememberSaveable { mutableStateOf(false) }
    val tabState = rememberSaveableStateHolder()
    val pickerOpen = tab == ClockDestination.Clock && showCityPicker
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val closePicker = { showCityPicker = false }
    BackHandler(enabled = pickerOpen && lifecycleState == Lifecycle.State.RESUMED, onBack = closePicker)

    // Keep the chrome and its opaque background inside the animated destination.
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (pickerOpen) R.string.world_clock_add_city else tab.labelRes)) },
                navigationIcon = { if (pickerOpen) AppBackButton(closePicker) },
                actions = { if (!pickerOpen) AppOverflowMenu(onSettings, onAbout) },
            )
        },
        bottomBar = {
            NavigationBar {
                ClockDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = tab == destination,
                        onClick = { tab = destination },
                        icon = {
                            Icon(painterResource(destination.iconRes), contentDescription = null)
                        },
                        label = { Text(stringResource(destination.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            tabState.SaveableStateProvider(tab.name) {
                when (tab) {
                    ClockDestination.Clock -> ClockScreen(
                        showPicker = showCityPicker,
                        onAddCityClick = { showCityPicker = true },
                    )
                    ClockDestination.Alarm -> AlarmListRoute(onAddAlarm, onEditAlarm)
                    ClockDestination.Timer -> TimerRoute()
                    ClockDestination.Stopwatch -> StopwatchScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailPage(title: String, goBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { AppBackButton(goBack) },
            )
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
            content()
        }
    }
}

@Composable
private fun AppBackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
    }
}

@Composable
private fun AppOverflowMenu(onSettings: () -> Unit, onAbout: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.action_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_title)) },
                onClick = {
                    expanded = false
                    onSettings()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.about_title)) },
                onClick = {
                    expanded = false
                    onAbout()
                },
            )
        }
    }
}
