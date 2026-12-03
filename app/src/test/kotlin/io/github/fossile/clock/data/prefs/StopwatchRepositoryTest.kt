package io.github.fossile.clock.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import io.github.fossile.clock.model.StopwatchAction
import io.github.fossile.clock.model.StopwatchSession
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StopwatchRepositoryTest {

    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var dataStore: DataStore<Preferences>

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        file = File(context.cacheDir, "stopwatch-${UUID.randomUUID()}.preferences_pb")
        openStore()
    }

    @After
    fun tearDown() {
        runBlocking { closeStore() }
        file.delete()
    }

    @Test
    fun `running session and laps restore from disk on the same boot`() = runTest {
        val repo = repository()
        repo.applyAction(StopwatchAction.Start, 100L)
        repo.applyAction(StopwatchAction.Lap, 1_100L)

        closeStore()
        openStore()

        val restored = requireNotNull(repository().session.first())
        assertEquals(StopwatchSession(0L, 100L, listOf(1_000L)), restored)
        assertEquals(2_000L, restored.elapsedAt(2_100L))
    }

    @Test
    fun `paused session restores without a running timestamp and reset removes it`() = runTest {
        val repo = repository()
        repo.applyAction(StopwatchAction.Start, 100L)
        repo.applyAction(StopwatchAction.Pause, 800L)

        assertEquals(StopwatchSession(700L, null), repository().session.first())

        repo.applyAction(StopwatchAction.Reset, 900L)
        assertNull(repository().session.first())
    }

    @Test
    fun `reboot invalidates both running and paused sessions`() = runTest {
        val repo = repository()
        repo.applyAction(StopwatchAction.Start, 100L)
        repo.applyAction(StopwatchAction.Lap, 500L)
        val afterReboot = repository(bootCount = 2)
        assertNull(afterReboot.session.first())

        repo.applyAction(StopwatchAction.Pause, 800L)
        assertNull(afterReboot.session.first())

        afterReboot.applyAction(StopwatchAction.Start, 900L)
        assertEquals(StopwatchSession(0L, 900L), afterReboot.session.first())
    }

    @Test
    fun `unknown boot count falls back to a session that does not persist`() = runTest {
        repository().applyAction(StopwatchAction.Start, 100L)
        val inMemory = repository(bootCount = null)

        assertNull(inMemory.session.first())
        inMemory.applyAction(StopwatchAction.Start, 800L)
        assertEquals(StopwatchSession(0L, 800L), inMemory.session.first())
        assertNull(repository(bootCount = null).session.first())
        assertEquals(StopwatchSession(0L, 100L), repository().session.first())
    }

    @Test
    fun `concurrent laps do not overwrite each other`() = runTest {
        val repo = repository()
        repo.applyAction(StopwatchAction.Start, 100L)

        val writes = List(4) { launch { repo.applyAction(StopwatchAction.Lap, 200L) } }
        writes.forEach { it.join() }

        assertEquals(List(4) { 100L }, repo.session.first()?.splitsMillis)
    }

    @Test
    fun `malformed persisted lap data does not restore`() = runTest {
        val repo = repository()
        repo.applyAction(StopwatchAction.Start, 100L)
        dataStore.edit { it[stringPreferencesKey("stopwatch_splits")] = "100,not-a-time" }

        assertNull(repo.session.first())
    }

    private fun repository(bootCount: Int? = 1) = StopwatchRepository(dataStore, bootCount)

    private fun openStore() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
    }

    private suspend fun closeStore() {
        scope.cancel()
        scope.coroutineContext[Job]?.join()
    }
}
