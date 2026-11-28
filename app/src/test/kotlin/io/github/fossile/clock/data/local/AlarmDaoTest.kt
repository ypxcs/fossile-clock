package io.github.fossile.clock.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.fossile.clock.data.AlarmRepository
import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.DaysOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AlarmDaoTest {

    private lateinit var database: ClockDatabase
    private lateinit var repository: AlarmRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ClockDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = AlarmRepository(database.alarmDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `saved alarm is observable with its generated id`() = runTest {
        val id = repository.save(Alarm(hour = 7, minute = 15, label = "Standup"))

        val alarms = repository.observeAlarms().first()
        assertEquals(1, alarms.size)
        assertEquals(id, alarms.single().id)
        assertEquals("Standup", alarms.single().label)
    }

    @Test
    fun `alarms are ordered by time then id`() = runTest {
        repository.save(Alarm(hour = 9, minute = 0))
        repository.save(Alarm(hour = 6, minute = 45))
        repository.save(Alarm(hour = 6, minute = 5))

        val times = repository.observeAlarms().first().map { it.hour to it.minute }
        assertEquals(listOf(6 to 5, 6 to 45, 9 to 0), times)
    }

    @Test
    fun `saving an existing alarm updates in place`() = runTest {
        val id = repository.save(Alarm(hour = 7, minute = 0, label = "Old"))
        val stored = requireNotNull(repository.getAlarm(id))

        repository.save(stored.copy(label = "New", days = DaysOfWeek.WEEKEND))

        val updated = requireNotNull(repository.getAlarm(id))
        assertEquals(1, repository.observeAlarms().first().size)
        assertEquals("New", updated.label)
        assertEquals(DaysOfWeek.WEEKEND, updated.days)
    }

    @Test
    fun `setEnabled changes only the flag`() = runTest {
        val id = repository.save(Alarm(hour = 7, minute = 0, label = "Keep", enabled = true))

        repository.setEnabled(id, false)

        val updated = requireNotNull(repository.getAlarm(id))
        assertFalse(updated.enabled)
        assertEquals("Keep", updated.label)
    }

    @Test
    fun `delete removes the alarm`() = runTest {
        val id = repository.save(Alarm(hour = 7, minute = 0))

        repository.delete(id)

        assertNull(repository.getAlarm(id))
        assertTrue(repository.observeAlarms().first().isEmpty())
    }

    @Test
    fun `getEnabledAlarms returns only enabled alarms, time ordered`() = runTest {
        repository.save(Alarm(hour = 9, minute = 0, enabled = true))
        repository.save(Alarm(hour = 6, minute = 30, enabled = false))
        repository.save(Alarm(hour = 7, minute = 15, enabled = true))

        val enabled = repository.getEnabledAlarms()

        assertEquals(listOf(7 to 15, 9 to 0), enabled.map { it.hour to it.minute })
    }
}
