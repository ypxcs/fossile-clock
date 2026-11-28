package io.github.fossile.clock.data

import io.github.fossile.clock.data.local.AlarmDao
import io.github.fossile.clock.data.local.toDomain
import io.github.fossile.clock.data.local.toEntity
import io.github.fossile.clock.model.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Domain-typed access to stored alarms. Keeps Room types out of the UI and of the
 * (future) scheduling layer.
 */
class AlarmRepository(private val dao: AlarmDao) {

    fun observeAlarms(): Flow<List<Alarm>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    fun observeAlarm(id: Long): Flow<Alarm?> =
        dao.observeById(id).map { it?.toDomain() }

    suspend fun getAlarm(id: Long): Alarm? = dao.getById(id)?.toDomain()

    /** Snapshot of the alarms that should currently be scheduled. */
    suspend fun getEnabledAlarms(): List<Alarm> = dao.getEnabled().map { it.toDomain() }

    /** Inserts when [alarm] has no id, otherwise updates. Returns the row id. */
    suspend fun save(alarm: Alarm): Long =
        if (alarm.id == Alarm.NO_ID) {
            dao.insert(alarm.toEntity())
        } else {
            dao.update(alarm.toEntity())
            alarm.id
        }

    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun delete(id: Long) = dao.deleteById(id)
}
