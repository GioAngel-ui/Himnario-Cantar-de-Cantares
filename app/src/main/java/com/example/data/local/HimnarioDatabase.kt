package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CantoEntity::class, HistorialEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HimnarioDatabase : RoomDatabase() {
    abstract fun cantoDao(): CantoDao
    abstract fun historialDao(): HistorialDao

    companion object {
        @Volatile
        private var INSTANCE: HimnarioDatabase? = null

        fun getInstance(context: Context): HimnarioDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HimnarioDatabase::class.java,
                    "himnario_cantar_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
