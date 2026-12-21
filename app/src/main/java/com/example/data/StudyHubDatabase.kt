package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StudySiteEntity::class],
    version = 3,
    exportSchema = false
)
abstract class StudyHubDatabase : RoomDatabase() {
    abstract fun studySiteDao(): StudySiteDao

    companion object {
        @Volatile
        private var instance: StudyHubDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_sites ADD COLUMN autoFillEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE study_sites ADD COLUMN autoFillAutoSubmit INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): StudyHubDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyHubDatabase::class.java,
                    "study_hub.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
