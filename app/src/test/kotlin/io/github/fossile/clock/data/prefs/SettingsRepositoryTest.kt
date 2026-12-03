package io.github.fossile.clock.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsRepositoryTest {

    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var repository: SettingsRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        file = File(context.cacheDir, "settings-${UUID.randomUUID()}.preferences_pb")
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) { file }
        repository = SettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun `unset preference reads as null`() = runTest {
        assertNull(repository.preferences.first().use24HourFormat)
    }

    @Test
    fun `set then read round trips`() = runTest {
        repository.setUse24HourFormat(true)

        assertEquals(true, repository.preferences.first().use24HourFormat)

        repository.setUse24HourFormat(false)

        assertEquals(false, repository.preferences.first().use24HourFormat)
    }

    @Test
    fun `clear returns the preference to null`() = runTest {
        repository.setUse24HourFormat(true)

        repository.setUse24HourFormat(null)

        assertNull(repository.preferences.first().use24HourFormat)
    }

    @Test
    fun `appearance defaults to system theme and the app palette`() = runTest {
        val expected = AppPreferences(themeMode = ThemeMode.System, dynamicColor = false)
        assertEquals(expected, AppPreferences())
        assertEquals(expected, repository.preferences.first())
    }

    @Test
    fun `an explicit dynamic color opt-in is preserved when other settings change`() = runTest {
        repository.setDynamicColor(true)
        repository.setThemeMode(ThemeMode.Light)

        assertEquals(AppPreferences(themeMode = ThemeMode.Light, dynamicColor = true), repository.preferences.first())
    }

    @Test
    fun `appearance changes preserve other preferences`() = runTest {
        repository.setUse24HourFormat(false)
        repository.setThemeMode(ThemeMode.Dark)
        repository.setDynamicColor(false)

        assertEquals(AppPreferences(ThemeMode.Dark, false, false), repository.preferences.first())

        repository.setUse24HourFormat(null)
        repository.setThemeMode(ThemeMode.Light)
        assertEquals(AppPreferences(ThemeMode.Light, false, null), repository.preferences.first())
    }
}
