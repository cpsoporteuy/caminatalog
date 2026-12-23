package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [WalkSession::class], version = 1, exportSchema = false)
abstract class CaminataDatabase : RoomDatabase() {
    abstract fun walkDao(): WalkDao

    companion object {
        @Volatile
        private var INSTANCE: CaminataDatabase? = null

        fun getInstance(context: Context): CaminataDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CaminataDatabase::class.java,
                    "caminatalog.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
