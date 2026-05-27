package com.myapp.careforher

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myapp.careforher.data.local.CareDatabase
import com.myapp.careforher.data.local.DailyLogEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CareDaoTest {
    @Test
    fun dailyLogRoundTripsThroughRoom() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CareDatabase::class.java
        ).build()
        val dao = database.careDao()

        dao.upsertDailyLog(
            DailyLogEntity(
                date = "2026-05-26",
                morningMedicine = true,
                balancedMeals = true,
                movement = false,
                eveningMedicine = false,
                completedMedicineIds = "metformin_morning",
                mood = "Steady",
                symptom = "Fatigue",
                buzzCount = 1,
                updatedAt = "2026-05-26T08:00:00"
            )
        )

        val saved = dao.observeDailyLog("2026-05-26").first()

        assertEquals("Steady", saved?.mood)
        assertEquals(1, saved?.buzzCount)
        database.close()
    }
}
