package io.github.fossile.clock.data.local

import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.AlarmSound
import io.github.fossile.clock.model.DaysOfWeek
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmMapperTest {

    @Test
    fun `entity round trips through the domain model`() {
        val alarm = Alarm(
            id = 42,
            hour = 6,
            minute = 30,
            days = DaysOfWeek.WEEKDAYS,
            label = "Wake up",
            enabled = false,
            vibrate = false,
            ringtoneUri = "content://settings/system/alarm_alert",
            snoozeMinutes = 5,
        )

        assertEquals(alarm, alarm.toEntity().toDomain())
    }

    @Test
    fun `domain defaults survive the round trip`() {
        val entity = Alarm(hour = 23, minute = 59).toEntity()

        assertEquals(0L, entity.id)
        assertEquals(DaysOfWeek.NONE, entity.daysMask)
        assertEquals(Alarm.DEFAULT_SNOOZE_MINUTES, entity.snoozeMinutes)
        assertEquals(Alarm(hour = 23, minute = 59), entity.toDomain())
    }

    @Test
    fun `day mask is preserved verbatim`() {
        val days = DaysOfWeek.of(DayOfWeek.MONDAY, DayOfWeek.SATURDAY)

        assertEquals(days.mask, Alarm(hour = 1, minute = 0, days = days).toEntity().daysMask)
    }

    @Test
    fun `silent ringtone survives the round trip`() {
        val alarm = Alarm(hour = 6, minute = 0, ringtoneUri = AlarmSound.SILENT)

        assertEquals(AlarmSound.SILENT, alarm.toEntity().toDomain().ringtoneUri)
    }
}
