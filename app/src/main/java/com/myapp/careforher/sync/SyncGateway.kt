package com.myapp.careforher.sync

import com.myapp.careforher.domain.CycleLog
import com.myapp.careforher.domain.DailyLog
import com.myapp.careforher.domain.LoveNote
import com.myapp.careforher.domain.MedicineSchedule

interface SyncGateway {
    suspend fun syncDailyLog(log: DailyLog)
    suspend fun syncCycleLog(log: CycleLog)
    suspend fun syncLoveNote(note: LoveNote)
    suspend fun syncMedicineSchedule(schedule: MedicineSchedule)
    suspend fun deleteMedicineSchedule(scheduleId: String)
    suspend fun sendBuzz(targetTask: String)
}

class NoopSyncGateway : SyncGateway {
    override suspend fun syncDailyLog(log: DailyLog) = Unit
    override suspend fun syncCycleLog(log: CycleLog) = Unit
    override suspend fun syncLoveNote(note: LoveNote) = Unit
    override suspend fun syncMedicineSchedule(schedule: MedicineSchedule) = Unit
    override suspend fun deleteMedicineSchedule(scheduleId: String) = Unit
    override suspend fun sendBuzz(targetTask: String) = Unit
}
