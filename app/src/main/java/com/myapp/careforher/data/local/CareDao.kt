package com.myapp.careforher.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CareDao {
    @Query("SELECT * FROM daily_logs WHERE date = :date LIMIT 1")
    fun observeDailyLog(date: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE date = :date LIMIT 1")
    suspend fun getDailyLog(date: String): DailyLogEntity?

    @Query("SELECT * FROM daily_logs ORDER BY date DESC LIMIT :limit")
    fun observeRecentDailyLogs(limit: Int): Flow<List<DailyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Query("SELECT * FROM cycle_logs ORDER BY startDate ASC")
    fun observeCycleLogs(): Flow<List<CycleLogEntity>>

    @Query("SELECT * FROM cycle_logs ORDER BY startDate ASC")
    suspend fun getCycleLogs(): List<CycleLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCycleLog(log: CycleLogEntity)

    @Query("SELECT * FROM love_notes ORDER BY createdAt DESC")
    fun observeLoveNotes(): Flow<List<LoveNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoveNote(note: LoveNoteEntity)

    @Query("SELECT * FROM medicine_schedules ORDER BY time ASC")
    fun observeMedicineSchedules(): Flow<List<MedicineScheduleEntity>>

    @Query("SELECT * FROM medicine_schedules ORDER BY time ASC")
    suspend fun getMedicineSchedules(): List<MedicineScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedicineSchedule(schedule: MedicineScheduleEntity)

    @Query("DELETE FROM medicine_schedules WHERE id = :scheduleId")
    suspend fun deleteMedicineSchedule(scheduleId: String)

    @androidx.room.Transaction
    suspend fun clearAll() {
        clearDailyLogs()
        clearCycleLogs()
        clearLoveNotes()
        clearMedicineSchedules()
    }

    @Query("DELETE FROM daily_logs")
    suspend fun clearDailyLogs()

    @Query("DELETE FROM cycle_logs")
    suspend fun clearCycleLogs()

    @Query("DELETE FROM love_notes")
    suspend fun clearLoveNotes()

    @Query("DELETE FROM medicine_schedules")
    suspend fun clearMedicineSchedules()
}
