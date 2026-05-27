package com.myapp.careforher.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DailyLogEntity::class,
        CycleLogEntity::class,
        LoveNoteEntity::class,
        MedicineScheduleEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class CareDatabase : RoomDatabase() {
    abstract fun careDao(): CareDao

    companion object {
        @Volatile
        private var instance: CareDatabase? = null

        fun get(context: Context): CareDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CareDatabase::class.java,
                    "care_for_her.db"
                ).fallbackToDestructiveMigration(true).build().also { instance = it }
            }
        }
    }
}
