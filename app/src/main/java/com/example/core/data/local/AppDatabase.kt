package com.example.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RouterProfileEntity::class,
        DeviceRecordEntity::class,
        ParentalRuleEntity::class,
        SpeedTestEntity::class,
        UsageSnapshotEntity::class,
        QuotaConfigEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun routerProfileDao(): RouterProfileDao
    abstract fun deviceRecordDao(): DeviceRecordDao
    abstract fun parentalRuleDao(): ParentalRuleDao
    abstract fun speedTestDao(): SpeedTestDao
    abstract fun usageSnapshotDao(): UsageSnapshotDao
    abstract fun quotaConfigDao(): QuotaConfigDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "router_salahovich.db"
                ).fallbackToDestructiveMigration(true).build().also { instance = it }
            }
        }
    }
}
