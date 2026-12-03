package io.github.fossile.clock.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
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
private const val ALARM_EDIT_ROUTE = "alarm_edit"
private const val ALARM_EDIT_ROUTE_PATTERN = "$ALARM_EDIT_ROUTE?$ARG_ALARM_ID={$ARG_ALARM_ID}"
private const val SETTINGS_ROUTE = "settings"
private const val ABOUT_ROUTE = "about"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FossileClockApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route
    val tab = ClockDestination.entries.firstOrNull { it.route == currentRoute }

    Scaffold(
        topBar = {
            when {
                tab != null -> TopAppBar(
                    title = { Text(stringResource(tab.labelRes)) },
                    actions = {
                        AppOverflowMenu(
                            onSettings = { navController.navigate(SETTINGS_ROUTE) { launchSingleTop = true } },
                            onAbout = { navController.navigate(ABOUT_ROUTE) { launchSingleTop = true } },
                        )
                    },
                )
                currentRoute == SETTINGS_ROUTE || currentRoute == ABOUT_ROUTE -> TopAppBar(
                    title = {
                        Text(stringResource(if (currentRoute == SETTINGS_ROUTE) R.string.settings_title else R.string.about_title))
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.action_back))
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (tab != null) {
                NavigationBar {
                    ClockDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                        val label = stringResource(destination.labelRes)

                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(destination.iconRes),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ClockDestination.Clock.route,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable(ClockDestination.Clock.route) { ClockScreen() }

            composable(ClockDestination.Alarm.route) {
                AlarmListRoute(
                    onAddAlarm = { navController.navigate(ALARM_EDIT_ROUTE) },
                    onEditAlarm = { id -> navController.navigate("$ALARM_EDIT_ROUTE?$ARG_ALARM_ID=$id") },
                )
            }

            composable(ClockDestination.Timer.route) { TimerRoute() }
            composable(ClockDestination.Stopwatch.route) { StopwatchScreen() }
            composable(SETTINGS_ROUTE) { SettingsScreen() }
            composable(ABOUT_ROUTE) { AboutScreen() }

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
                    onDone = { navController.popBackStack() },
                )
            }
        }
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
