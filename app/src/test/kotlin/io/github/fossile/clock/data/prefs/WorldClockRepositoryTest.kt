package io.github.fossile.clock.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorldClockRepositoryTest {
    private lateinit var context: Context
    private lateinit var file: File
    private lateinit var job: CompletableJob

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        file = File(context.cacheDir, "world-clock-${UUID.randomUUID()}.preferences_pb")
        job = SupervisorJob()
    }

    @After
    fun tearDown() {
        runBlocking {
            job.cancel()
            job.join()
        }
        file.delete()
    }

    @Test
    fun `bundled catalog loads with distinct cities that can share a name or a time zone`() = runTest {
        val cities = repository().loadCatalog()

        assertTrue(cities.size >= 100)
        assertEquals(cities.size, cities.map { it.id }.toSet().size)
        assertEquals(setOf("England", "Ontario"), cities.filter { it.name == "London" }.map { it.region }.toSet())
        assertTrue(cities.count { it.zone.id == "America/New_York" } > 1)
    }

    @Test
    fun `saved cities restore without duplicates and can be removed`() = runTest {
        val repo = repository()
        assertEquals(emptySet<String>(), repo.savedCityIds.first())

        repo.setSaved("2643743", true)
        repo.setSaved("6058560", true)
        repo.setSaved("6058560", true)
        job.cancel()
        job.join()
        job = SupervisorJob()

        val restored = repository()
        assertEquals(setOf("2643743", "6058560"), restored.savedCityIds.first())
        restored.setSaved("2643743", false)
        assertEquals(setOf("6058560"), restored.savedCityIds.first())
    }

    private fun repository(): WorldClockRepository {
        val scope = CoroutineScope(job + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(scope = scope) { file }
        return WorldClockRepository(store, context.assets)
    }
}
