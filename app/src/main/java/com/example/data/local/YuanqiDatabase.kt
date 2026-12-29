package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CheckInRecord::class, DailyPlan::class],
    version = 1,
    exportSchema = false,
)
abstract class YuanqiDatabase : RoomDatabase() {
    abstract fun checkInDao(): CheckInDao
    abstract fun dailyPlanDao(): DailyPlanDao

    companion object {
        @Volatile
        private var instance: YuanqiDatabase? = null

        fun getInstance(context: Context): YuanqiDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    YuanqiDatabase::class.java,
                    "yuanqi_checkin_journal.db",
                ).build().also { instance = it }
            }
        }
    }
}
