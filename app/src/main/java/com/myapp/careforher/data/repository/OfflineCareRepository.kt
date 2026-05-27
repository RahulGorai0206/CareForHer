package com.myapp.careforher.data.repository

import com.myapp.careforher.data.local.CareDao
import com.myapp.careforher.data.local.toEntity
import com.myapp.careforher.domain.CycleLog
import com.myapp.careforher.domain.DailyLog
import com.myapp.careforher.domain.LoveNote
import com.myapp.careforher.domain.MedicineSchedule
import com.myapp.careforher.domain.Role
import com.myapp.careforher.sync.SyncGateway
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

class OfflineCareRepository(
    private val dao: CareDao,
    private val syncGateway: SyncGateway
) : CareRepository {
    override fun observeToday(date: LocalDate): Flow<DailyLog> {
        return dao.observeDailyLog(date.toString()).map { it?.toDomain() ?: emptyLog(date) }
    }

    override fun observeRecentLogs(limit: Int): Flow<List<DailyLog>> {
        return dao.observeRecentDailyLogs(limit).map { logs -> logs.map { it.toDomain() } }
    }

    override fun observeCycleLogs(): Flow<List<CycleLog>> {
        return dao.observeCycleLogs().map { logs -> logs.map { it.toDomain() } }
    }

    override fun observeLoveNotes(): Flow<List<LoveNote>> {
        return dao.observeLoveNotes().map { notes -> notes.map { it.toDomain() } }
    }

    override fun observeMedicineSchedules(): Flow<List<MedicineSchedule>> {
        return dao.observeMedicineSchedules().map { schedules -> schedules.map { it.toDomain() } }
    }

    override suspend fun toggleTask(date: LocalDate, taskId: String) {
        val current = currentLog(date)
        val updated = when {
            taskId.startsWith("med:") -> {
                val id = taskId.removePrefix("med:")
                val next = if (id in current.completedMedicineIds) current.completedMedicineIds - id else current.completedMedicineIds + id
                current.copy(completedMedicineIds = next)
            }
            taskId == "diet" -> current.copy(balancedMeals = !current.balancedMeals)
            taskId == "movement" -> current.copy(movement = !current.movement)
            else -> current
        }.touch()
        dao.upsertDailyLog(updated.toEntity())
        runCatching { syncGateway.syncDailyLog(updated) }
    }

    override suspend fun setMood(date: LocalDate, mood: String) {
        val updated = currentLog(date).copy(mood = mood).touch()
        dao.upsertDailyLog(updated.toEntity())
        runCatching { syncGateway.syncDailyLog(updated) }
    }

    override suspend fun setSymptom(date: LocalDate, symptom: String) {
        val updated = currentLog(date).copy(symptom = symptom).touch()
        dao.upsertDailyLog(updated.toEntity())
        runCatching { syncGateway.syncDailyLog(updated) }
    }

    override suspend fun sendBuzz(date: LocalDate, taskId: String) {
        val current = currentLog(date)
        val updated = current.copy(buzzCount = current.buzzCount + 1).touch()
        dao.upsertDailyLog(updated.toEntity())
        runCatching { syncGateway.syncDailyLog(updated) }
        runCatching { syncGateway.sendBuzz(taskId) }
    }

    override suspend fun sendLoveNote(message: String, role: Role) {
        val note = LoveNote(message = message, fromRole = role, createdAt = LocalDateTime.now())
        dao.insertLoveNote(note.toEntity())
        runCatching { syncGateway.syncLoveNote(note) }
    }

    override suspend fun addCycleStart(date: LocalDate) {
        val log = CycleLog(startDate = date, endDate = null, notes = "Logged in Care for Her")
        dao.upsertCycleLog(log.toEntity())
        runCatching { syncGateway.syncCycleLog(log) }
    }

    override suspend fun saveMedicineSchedule(schedule: MedicineSchedule) {
        dao.upsertMedicineSchedule(schedule.toEntity())
        runCatching { syncGateway.syncMedicineSchedule(schedule) }
    }

    override suspend fun deleteMedicineSchedule(scheduleId: String) {
        dao.deleteMedicineSchedule(scheduleId)
        runCatching { syncGateway.deleteMedicineSchedule(scheduleId) }
    }

    private suspend fun currentLog(date: LocalDate): DailyLog {
        return dao.getDailyLog(date.toString())?.toDomain() ?: emptyLog(date)
    }

    private fun emptyLog(date: LocalDate): DailyLog = DailyLog(
        date = date,
        morningMedicine = false,
        balancedMeals = false,
        movement = false,
        eveningMedicine = false,
        completedMedicineIds = emptySet(),
        mood = "Tender",
        symptom = "Cramps",
        buzzCount = 0,
        updatedAt = LocalDateTime.now()
    )

    private fun DailyLog.touch(): DailyLog = copy(updatedAt = LocalDateTime.now())
}
