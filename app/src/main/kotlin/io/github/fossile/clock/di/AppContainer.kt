package io.github.fossile.clock.di

import android.content.Context
import androidx.room.Room
import io.github.fossile.clock.alarm.AlarmScheduler
import io.github.fossile.clock.data.AlarmRepository
import io.github.fossile.clock.data.local.ClockDatabase
import io.github.fossile.clock.data.prefs.SettingsRepository
import io.github.fossile.clock.data.prefs.settingsDataStore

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

    private companion object {
        const val DATABASE_NAME = "clock.db"
    }
}
