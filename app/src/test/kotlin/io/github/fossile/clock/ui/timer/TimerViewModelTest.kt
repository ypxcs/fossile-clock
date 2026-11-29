package io.github.fossile.clock.ui.timer

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import io.github.fossile.clock.data.prefs.TimerRepository
import io.github.fossile.clock.model.TimerState
import io.github.fossile.clock.timer.TimerController
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowAlarmManager

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TimerViewModelTest {

    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var repository: TimerRepository
    private lateinit var controller: TimerController

    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val application = ApplicationProvider.getApplicationContext<Application>()
        file = File(application.cacheDir, "timer-${UUID.randomUUID()}.preferences_pb")
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { file }
        repository = TimerRepository(dataStore)
        controller = TimerController(application, repository, clock = { now })
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
        Dispatchers.resetMain()
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
    }

    @Test
    fun `typing the fields builds the duration the timer will run for`() = runBlocking {
        val viewModel = TimerViewModel(controller)

        viewModel.setMinutes("2")
        viewModel.setSeconds("30")

        val state = withTimeout(5_000) {
            viewModel.uiState.first { it.minutes == "2" && it.seconds == "30" }
        }
        assertEquals(150_000L, state.durationMillis)
        assertTrue(state.canStart)
    }

    @Test
    fun `a preset replaces the whole duration`() = runBlocking {
        val viewModel = TimerViewModel(controller)
        viewModel.setHours("1")
        viewModel.setSeconds("45")

        viewModel.applyPreset(5)

        val state = withTimeout(5_000) { viewModel.uiState.first { it.minutes == "5" } }
        assertEquals("", state.hours)
        assertEquals("", state.seconds)
        assertEquals(300_000L, state.durationMillis)
    }

    @Test
    fun `starting launches a countdown of the entered duration`() = runBlocking {
        val viewModel = TimerViewModel(controller)
        viewModel.applyPreset(5)

        viewModel.start()

        val stored = withTimeout(5_000) { repository.state.first { it is TimerState.Running } }
        assertEquals(now + 300_000L, (stored as TimerState.Running).endAtMillis)
    }
}
