package io.github.fossile.clock.ui.alarm

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.fossile.clock.alarm.AlarmScheduler
import io.github.fossile.clock.data.AlarmRepository
import io.github.fossile.clock.data.local.ClockDatabase
import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.AlarmSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowAlarmManager

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AlarmEditViewModelTest {

    private lateinit var database: ClockDatabase
    private lateinit var repository: AlarmRepository
    private lateinit var scheduler: AlarmScheduler

    @Before
    fun setUp() {
        // Unconfined keeps the view model's Main-dispatched work eager; the suspended
        // Room writes are awaited with real timeouts below.
        Dispatchers.setMain(Dispatchers.Unconfined)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ClockDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = AlarmRepository(database.alarmDao())
        scheduler = AlarmScheduler(ApplicationProvider.getApplicationContext())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
    }

    @Test
    fun `a new alarm starts with the default ring options`() = runBlocking {
        val viewModel = AlarmEditViewModel(repository, scheduler, Alarm.NO_ID)

        val state = viewModel.uiState.value

        assertTrue(state.vibrate)
        assertNull(state.ringtoneUri)
        assertEquals(Alarm.DEFAULT_SNOOZE_MINUTES, state.snoozeMinutes)
    }

    @Test
    fun `editing loads the stored ring options`() = runBlocking {
        val id = repository.save(
            Alarm(
                hour = 7,
                minute = 0,
                vibrate = false,
                ringtoneUri = "content://media/external/audio/media/42",
                snoozeMinutes = 20,
            ),
        )

        val viewModel = AlarmEditViewModel(repository, scheduler, id)
        val state = withTimeout(5_000) { viewModel.uiState.first { it.isLoaded } }

        assertFalse(state.vibrate)
        assertEquals("content://media/external/audio/media/42", state.ringtoneUri)
        assertEquals(20, state.snoozeMinutes)
    }

    @Test
    fun `saving persists the edited ring options`() = runBlocking {
        val viewModel = AlarmEditViewModel(repository, scheduler, Alarm.NO_ID)

        viewModel.setVibrate(false)
        viewModel.setRingtone(AlarmSound.Silent)
        viewModel.setSnoozeMinutes(15)
        viewModel.save(onSaved = {})

        val stored = withTimeout(5_000) {
            repository.observeAlarms().first { it.isNotEmpty() }.single()
        }
        assertFalse(stored.vibrate)
        assertEquals(AlarmSound.SILENT, stored.ringtoneUri)
        assertEquals(15, stored.snoozeMinutes)
    }
}