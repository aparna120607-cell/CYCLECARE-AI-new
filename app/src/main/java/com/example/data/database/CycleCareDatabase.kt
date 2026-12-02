package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.database.dao.CycleSettingsDao
import com.example.data.database.dao.DailyWellnessDao
import com.example.data.database.dao.PeriodDao
import com.example.data.database.dao.ReminderDao
import com.example.data.database.dao.SymptomDao
import com.example.data.database.dao.UserPreferencesDao
import com.example.data.database.entity.CycleSettingsEntity
import com.example.data.database.entity.DailyWellnessEntity
import com.example.data.database.entity.PeriodEntity
import com.example.data.database.entity.ReminderEntity
import com.example.data.database.entity.SymptomEntity
import com.example.data.database.entity.UserPreferencesEntity

@Database(
    entities = [
        PeriodEntity::class,
        SymptomEntity::class,
        DailyWellnessEntity::class,
        CycleSettingsEntity::class,
        ReminderEntity::class,
        UserPreferencesEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class CycleCareDatabase : RoomDatabase() {
    abstract fun periodDao(): PeriodDao
    abstract fun symptomDao(): SymptomDao
    abstract fun dailyWellnessDao(): DailyWellnessDao
    abstract fun cycleSettingsDao(): CycleSettingsDao
    abstract fun reminderDao(): ReminderDao
    abstract fun userPreferencesDao(): UserPreferencesDao

    companion object {
        private const val DATABASE_NAME = "cyclecare_local.db"

        @Volatile
        private var INSTANCE: CycleCareDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved schema migration path for future CycleCare releases.
            }
        }

        fun getInstance(context: Context): CycleCareDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CycleCareDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
