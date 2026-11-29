package io.github.fossile.clock.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import io.github.fossile.clock.model.TimerState
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TimerRepositoryTest {

    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var repository: TimerRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        file = File(context.cacheDir, "timer-${UUID.randomUUID()}.preferences_pb")
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { file }
        repository = TimerRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun `an unset timer reads as idle`() = runTest {
        assertEquals(TimerState.Idle, repository.state.first())
    }

    @Test
    fun `a running timer round trips with its end instant`() = runTest {
        val running = TimerState.Running(endAtMillis = 5_000L, durationMillis = 3_000L)

        repository.save(running)

        assertEquals(running, repository.state.first())
    }

    @Test
    fun `a paused timer round trips with its remaining time`() = runTest {
        val paused = TimerState.Paused(remainingMillis = 1_000L, durationMillis = 3_000L)

        repository.save(paused)

        assertEquals(paused, repository.state.first())
    }

    @Test
    fun `pausing drops the stale end instant`() = runTest {
        repository.save(TimerState.Running(endAtMillis = 5_000L, durationMillis = 3_000L))

        repository.save(TimerState.Paused(remainingMillis = 1_000L, durationMillis = 3_000L))

        assertEquals(TimerState.Paused(1_000L, 3_000L), repository.state.first())
    }

    @Test
    fun `saving idle clears the timer`() = runTest {
        repository.save(TimerState.Running(endAtMillis = 5_000L, durationMillis = 3_000L))

        repository.save(TimerState.Idle)

        assertEquals(TimerState.Idle, repository.state.first())
    }
}
