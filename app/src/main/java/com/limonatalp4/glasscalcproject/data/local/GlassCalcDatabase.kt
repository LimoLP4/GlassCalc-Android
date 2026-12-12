package com.limonatalp4.glasscalcproject.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HistoryEntry::class],
    version = 1,
    exportSchema = false
)
abstract class GlassCalcDatabase : RoomDatabase() {

    abstract fun historyDao(): HistoryDao

    companion object {
        private const val DATABASE_NAME = "glass_calc_database"

        @Volatile
        private var INSTANCE: GlassCalcDatabase? = null

        fun getInstance(context: Context): GlassCalcDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GlassCalcDatabase::class.java,
                    DATABASE_NAME
                ).build().also { INSTANCE = it }
            }
        }

        internal fun createInMemory(context: Context): GlassCalcDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                GlassCalcDatabase::class.java
            ).allowMainThreadQueries().build()
    }
}
