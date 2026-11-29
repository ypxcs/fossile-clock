package io.github.fossile.clock

import android.app.Application
import io.github.fossile.clock.alarm.AlarmNotifications
import io.github.fossile.clock.di.AppContainer
import io.github.fossile.clock.timer.TimerNotifications

/**
 * Application entry point. Owns the single [AppContainer] instance for the process.
 */
class ClockApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlarmNotifications.createChannels(this)
        TimerNotifications.createChannels(this)
    }
}
