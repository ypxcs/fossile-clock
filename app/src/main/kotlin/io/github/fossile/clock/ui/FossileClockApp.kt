package io.github.fossile.clock.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import io.github.fossile.clock.ui.alarm.AlarmEditRoute
import io.github.fossile.clock.ui.alarm.AlarmListRoute
import io.github.fossile.clock.ui.screens.ClockScreen
import io.github.fossile.clock.ui.screens.StopwatchScreen
import io.github.fossile.clock.ui.screens.TimerScreen

private const val ARG_ALARM_ID = "alarmId"
private const val ALARM_EDIT_ROUTE = "alarm_edit"
private const val ALARM_EDIT_ROUTE_PATTERN = "$ALARM_EDIT_ROUTE?$ARG_ALARM_ID={$ARG_ALARM_ID}"

@Composable
fun FossileClockApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showBottomBar = ClockDestination.entries.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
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
                                    contentDescription = label,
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
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(ClockDestination.Clock.route) { ClockScreen() }

            composable(ClockDestination.Alarm.route) {
                AlarmListRoute(
                    onAddAlarm = { navController.navigate(ALARM_EDIT_ROUTE) },
                    onEditAlarm = { id -> navController.navigate("$ALARM_EDIT_ROUTE?$ARG_ALARM_ID=$id") },
                )
            }

            composable(ClockDestination.Timer.route) { TimerScreen() }
            composable(ClockDestination.Stopwatch.route) { StopwatchScreen() }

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
