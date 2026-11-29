package io.github.fossile.clock.timer

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import io.github.fossile.clock.data.prefs.TimerRepository
import io.github.fossile.clock.model.TimerState
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
class TimerControllerTest {

    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var application: Application
    private lateinit var repository: TimerRepository
    private lateinit var controller: TimerController
    private lateinit var alarmManager: AlarmManager
    private lateinit var notificationManager: NotificationManager

    private var now = START_INSTANT

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        alarmManager = application.getSystemService(AlarmManager::class.java)
        notificationManager = application.getSystemService(NotificationManager::class.java)
        // The countdown notification is skipped without this permission.
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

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
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
    }

    @Test
    fun `starting persists a running timer, arms the alarm and posts the countdown`() = runBlocking {
        controller.start(durationMillis = 60_000L)

        val state = repository.state.first()
        assertEquals(TimerState.Running(endAtMillis = START_INSTANT + 60_000L, durationMillis = 60_000L), state)
        assertEquals(listOf(START_INSTANT + 60_000L), scheduledTriggerTimes())
        assertNotNull(
            shadowOf(notificationManager).getNotification(TimerNotifications.PROGRESS_NOTIFICATION_ID),
        )
    }

    @Test
    fun `a zero-length timer is ignored`() = runBlocking {
        controller.start(durationMillis = 0L)

        assertEquals(TimerState.Idle, repository.state.first())
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }

    @Test
    fun `pausing cancels the alarm and keeps the remaining time`() = runBlocking {
        controller.start(durationMillis = 60_000L)
        now += 20_000L

        controller.pause()

        assertEquals(TimerState.Paused(remainingMillis = 40_000L, durationMillis = 60_000L), repository.state.first())
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }

    @Test
    fun `resuming re-anchors the remaining time`() = runBlocking {
        controller.start(durationMillis = 60_000L)
        now += 20_000L
        controller.pause()
        now += 10_000L

        controller.resume()

        val state = repository.state.first()
        assertEquals(TimerState.Running(endAtMillis = now + 40_000L, durationMillis = 60_000L), state)
        assertEquals(listOf(now + 40_000L), scheduledTriggerTimes())
    }

    @Test
    fun `cancelling clears the timer, the alarm and the notification`() = runBlocking {
        controller.start(durationMillis = 60_000L)

        controller.cancel()

        assertEquals(TimerState.Idle, repository.state.first())
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
        assertNull(shadowOf(notificationManager).getNotification(TimerNotifications.PROGRESS_NOTIFICATION_ID))
    }

    @Test
    fun `a fired timer clears itself and rings`() = runBlocking {
        controller.start(durationMillis = 1_000L)
        shadowOf(application).clearStartedServices()

        controller.fire()

        assertEquals(TimerState.Idle, repository.state.first())
        assertEquals(
            TimerRingingService::class.java.name,
            shadowOf(application).nextStartedService?.component?.className,
        )
    }

    @Test
    fun `a stale fire does not ring`() = runBlocking {
        controller.fire()

        assertEquals(TimerState.Idle, repository.state.first())
        assertNull(shadowOf(application).nextStartedService)
    }

    @Test
    fun `after a reboot a running timer is re-armed and its countdown restored`() = runBlocking {
        repository.save(TimerState.Running(endAtMillis = now + 30_000L, durationMillis = 60_000L))

        controller.onBoot()

        assertEquals(listOf(now + 30_000L), scheduledTriggerTimes())
        assertNotNull(
            shadowOf(notificationManager).getNotification(TimerNotifications.PROGRESS_NOTIFICATION_ID),
        )
    }

    @Test
    fun `a timer that ended while the device was off is dropped`() = runBlocking {
        repository.save(TimerState.Running(endAtMillis = now - 1L, durationMillis = 60_000L))

        controller.onBoot()

        assertEquals(TimerState.Idle, repository.state.first())
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }

    @Test
    fun `after a reboot a paused timer is shown again without an alarm`() = runBlocking {
        repository.save(TimerState.Paused(remainingMillis = 25_000L, durationMillis = 60_000L))

        controller.onBoot()

        assertEquals(
            TimerState.Paused(remainingMillis = 25_000L, durationMillis = 60_000L),
            repository.state.first(),
        )
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
        assertNotNull(
            shadowOf(notificationManager).getNotification(TimerNotifications.PROGRESS_NOTIFICATION_ID),
        )
    }

    private fun scheduledTriggerTimes(): List<Long> =
        shadowOf(alarmManager).scheduledAlarms.map { requireNotNull(it.alarmClockInfo).triggerTime }

    private companion object {
        const val START_INSTANT = 1_700_000_000_000L
    }
}
