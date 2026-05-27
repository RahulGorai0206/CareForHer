package com.myapp.careforher.data.repository

import com.myapp.careforher.domain.CycleLog
import com.myapp.careforher.domain.DailyLog
import com.myapp.careforher.domain.LoveNote
import com.myapp.careforher.domain.MedicineSchedule
import com.myapp.careforher.domain.Role
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface CareRepository {
    fun observeToday(date: LocalDate): Flow<DailyLog>
    fun observeRecentLogs(limit: Int): Flow<List<DailyLog>>
    fun observeCycleLogs(): Flow<List<CycleLog>>
    fun observeLoveNotes(): Flow<List<LoveNote>>
    fun observeMedicineSchedules(): Flow<List<MedicineSchedule>>
    suspend fun toggleTask(date: LocalDate, taskId: String)
    suspend fun setMood(date: LocalDate, mood: String)
    suspend fun setSymptom(date: LocalDate, symptom: String)
    suspend fun sendBuzz(date: LocalDate, taskId: String)
    suspend fun sendLoveNote(message: String, role: Role)
    suspend fun addCycleStart(date: LocalDate)
    suspend fun saveMedicineSchedule(schedule: MedicineSchedule)
    suspend fun deleteMedicineSchedule(scheduleId: String)
}
