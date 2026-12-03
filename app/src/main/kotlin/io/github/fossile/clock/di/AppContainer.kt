package io.github.fossile.clock.di

import android.content.Context
import android.provider.Settings
import androidx.room.Room
import io.github.fossile.clock.alarm.AlarmScheduler
import io.github.fossile.clock.data.AlarmRepository
import io.github.fossile.clock.data.local.ClockDatabase
import io.github.fossile.clock.data.prefs.SettingsRepository
import io.github.fossile.clock.data.prefs.StopwatchRepository
import io.github.fossile.clock.data.prefs.TimerRepository
import io.github.fossile.clock.data.prefs.WorldClockRepository
import io.github.fossile.clock.data.prefs.settingsDataStore
import io.github.fossile.clock.timer.TimerController

/**
 * Manual dependency container, created once by [io.github.fossile.clock.ClockApplication]
 * and shared with composables and ViewModels. Kept explicit on purpose: the graph is
 * small enough that a DI framework would be more machinery than it is worth.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database: ClockDatabase = Room.databaseBuilder(
        appContext,
        ClockDatabase::class.java,
        DATABASE_NAME,
    ).build()

    val alarmRepository: AlarmRepository = AlarmRepository(database.alarmDao())

    val alarmScheduler: AlarmScheduler = AlarmScheduler(appContext)

    val settingsRepository: SettingsRepository = SettingsRepository(appContext.settingsDataStore)

    val timerRepository: TimerRepository = TimerRepository(appContext.settingsDataStore)

    val timerController: TimerController = TimerController(appContext, timerRepository)

    internal val worldClockRepository = WorldClockRepository(appContext.settingsDataStore, appContext.assets)

    internal val stopwatchRepository: StopwatchRepository by lazy {
        val bootCount = try {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.BOOT_COUNT, -1)
                .takeIf { it >= 0 }
        } catch (_: SecurityException) {
            null
        }
        StopwatchRepository(appContext.settingsDataStore, bootCount)
    }

    private companion object {
        const val DATABASE_NAME = "clock.db"
    }
}
