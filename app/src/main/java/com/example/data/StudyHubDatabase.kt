package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [StudySiteEntity::class],
    version = 2,
    exportSchema = false
)
abstract class StudyHubDatabase : RoomDatabase() {
    abstract fun studySiteDao(): StudySiteDao

    companion object {
        @Volatile
        private var instance: StudyHubDatabase? = null

        fun getInstance(context: Context): StudyHubDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyHubDatabase::class.java,
                    "study_hub.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
