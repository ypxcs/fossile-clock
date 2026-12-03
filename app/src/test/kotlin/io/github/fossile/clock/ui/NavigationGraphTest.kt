package io.github.fossile.clock.ui

import android.content.Context
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavigationGraphTest {
    @Test
    fun `home has no previous destination and tabs are not routes`() {
        val controller = createController()

        assertHomeIsRoot(controller)
        listOf("clock", "alarm", "timer", "stopwatch").forEach { route ->
            assertNull(controller.graph.findNode(route))
        }
    }

    @Test
    fun `settings and about each pop directly to home`() {
        val controller = createController()

        listOf("settings", "about").forEach { route ->
            controller.navigate(route)
            assertEquals(HOME_ROUTE, controller.previousBackStackEntry?.destination?.route)
            controller.popBackStack()
            assertHomeIsRoot(controller)
        }
    }

    @Test
    fun `new and existing alarm editors each pop directly to home`() {
        val controller = createController()

        listOf("alarm_edit" to 0L, "alarm_edit?alarmId=42" to 42L).forEach { (route, alarmId) ->
            controller.navigate(route)
            assertEquals(alarmId, controller.currentBackStackEntry?.arguments?.getLong("alarmId"))
            controller.popBackStack()
            assertHomeIsRoot(controller)
        }
    }

    private fun createController(): NavHostController {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return NavHostController(context).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
            graph = createGraph(startDestination = HOME_ROUTE) {
                fossileDestinations(this@apply)
            }
        }
    }

    private fun assertHomeIsRoot(controller: NavHostController) {
        assertEquals(HOME_ROUTE, controller.currentDestination?.route)
        assertNull(controller.previousBackStackEntry)
    }
}
