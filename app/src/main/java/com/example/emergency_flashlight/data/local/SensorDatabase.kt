package com.example.emergency_flashlight.data.local

import android.content.Context

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.example.emergency_flashlight.data.pending.PendingCloudDao
import com.example.emergency_flashlight.data.pending.PendingCloudRecord


@Database(
    entities = [
        SensorRecord::class,
        PendingCloudRecord::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SensorDatabase : RoomDatabase() {

    abstract fun sensorDao(): SensorDao

    abstract fun pendingCloudDao(): PendingCloudDao

    companion object {

        // Volatile потрібен, щоб усі потоки
        // бачили актуальне значення INSTANCE.
        @Volatile
        private var INSTANCE: SensorDatabase? = null


        // Міграція з першої версії БД на другу.
        // Створення таблиці невідправлених записів.
        private val MIGRATION_1_2 =
            object : Migration(1, 2) {

                override fun migrate(db: SupportSQLiteDatabase) {

                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS pending_cloud_records (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            deviceId TEXT NOT NULL,
                            timestamp INTEGER NOT NULL,
                            value REAL NOT NULL,
                            type TEXT NOT NULL,
                            x REAL NOT NULL,
                            y REAL NOT NULL,
                            z REAL NOT NULL
                        )
                        """.trimIndent()
                    )
                }
            }


        // ЛР7: міграція на третю версію БД.
        // Додаємо нові поля, не видаляючи старі дані.
        private val MIGRATION_2_3 =
            object : Migration(2, 3) {

                override fun migrate(db: SupportSQLiteDatabase) {

                    for (
                    table in listOf(
                        "sensor_records",
                        "pending_cloud_records"
                    )
                    ) {

                        db.execSQL(
                            "ALTER TABLE $table ADD COLUMN activityLabel TEXT NOT NULL DEFAULT 'Waiting'"
                        )

                        db.execSQL(
                            "ALTER TABLE $table ADD COLUMN activityConfidence REAL NOT NULL DEFAULT 0"
                        )

                        db.execSQL(
                            "ALTER TABLE $table ADD COLUMN critical INTEGER NOT NULL DEFAULT 0"
                        )

                        db.execSQL(
                            "ALTER TABLE $table ADD COLUMN lightOn INTEGER NOT NULL DEFAULT 0"
                        )
                    }

                    db.execSQL(
                        "ALTER TABLE pending_cloud_records ADD COLUMN triggerSource TEXT NOT NULL DEFAULT 'NONE'"
                    )

                    db.execSQL(
                        "ALTER TABLE pending_cloud_records ADD COLUMN syncKey TEXT NOT NULL DEFAULT ''"
                    )

                    // Генеруємо ключі для старих невідправлених записів.
                    db.execSQL(
                        "UPDATE pending_cloud_records SET syncKey = lower(hex(randomblob(16)))"
                    )
                }
            }


        // Singleton: у всьому застосунку
        // використовується один екземпляр БД.
        fun getDatabase(context: Context): SensorDatabase {

            return INSTANCE ?: synchronized(this) {

                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SensorDatabase::class.java,
                    "emergency_flashlight.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3
                    )
                    .build()
                    .also {
                        INSTANCE = it
                    }
            }
        }
    }
}