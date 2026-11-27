package com.example.emergency_flashlight.data.local

import android.content.Context

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase


@Database(
    entities = [
        SensorRecord::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SensorDatabase : RoomDatabase() {

    abstract fun sensorDao(): SensorDao

    companion object {

        // volatile потрібен, щоб усі потоки бачили актуальне значення INSTANCE.
        @Volatile
        private var INSTANCE: SensorDatabase? = null


        // Singleton:у всьому застосунку використовується один екземпляр БД.
        fun getDatabase(context: Context): SensorDatabase {

            return INSTANCE
                ?: synchronized(this) {

                    val instance =
                        Room.databaseBuilder(
                            context.applicationContext,
                            SensorDatabase::class.java,
                            "emergency_flashlight.db"
                        )
                            .build()

                    INSTANCE = instance
                    instance
                }
        }
    }
}