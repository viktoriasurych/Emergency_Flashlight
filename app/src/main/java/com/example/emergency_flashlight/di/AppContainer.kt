package com.example.emergency_flashlight.di

import android.content.Context

import com.example.emergency_flashlight.cloud.SensorRepository
import com.example.emergency_flashlight.data.local.SensorDatabase
import com.example.emergency_flashlight.data.local.SensorRecordRepository
import com.example.emergency_flashlight.data.pending.PendingCloudRepository


// ЛР7: Manual Dependency Injection.
class AppContainer(context: Context) {

    private val appContext =
        context.applicationContext

    // Єдиний екземпляр Room.
    val database by lazy {
        SensorDatabase.getDatabase(appContext)
    }

    // Repository для локальної історії.
    val sensorRecordRepository by lazy {

        SensorRecordRepository(
            database.sensorDao(),
            database
        )
    }

    // Repository для невідправлених записів.
    val pendingCloudRepository by lazy {

        PendingCloudRepository(
            database.pendingCloudDao()
        )
    }

    // Repository для роботи з Firebase.
    val sensorRepository by lazy {

        SensorRepository(
            appContext,
            pendingCloudRepository
        )
    }
}