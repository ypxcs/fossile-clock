package io.github.fossile.clock.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.fossile.clock.model.Alarm
import io.github.fossile.clock.model.DaysOfWeek

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val daysMask: Int,
    val label: String,
    val enabled: Boolean,
    val vibrate: Boolean,
    val ringtoneUri: String?,
    val snoozeMinutes: Int,
)

fun AlarmEntity.toDomain(): Alarm = Alarm(
    id = id,
    hour = hour,
    minute = minute,
    days = DaysOfWeek.fromMask(daysMask),
    label = label,
    enabled = enabled,
    vibrate = vibrate,
    ringtoneUri = ringtoneUri,
    snoozeMinutes = snoozeMinutes,
)

fun Alarm.toEntity(): AlarmEntity = AlarmEntity(
    id = id,
    hour = hour,
    minute = minute,
    daysMask = days.mask,
    label = label,
    enabled = enabled,
    vibrate = vibrate,
    ringtoneUri = ringtoneUri,
    snoozeMinutes = snoozeMinutes,
)
