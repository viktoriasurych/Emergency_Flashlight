package com.example.emergency_flashlight.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

import kotlin.math.roundToInt

//клас для роботи з даними Room взагалі
class SensorRecordRepository(
    private val sensorDao: SensorDao
) {

    // Останні 50 записів для графіка.
    val last50Records: Flow<List<SensorRecord>> =
        sensorDao.getLast50Records()

    suspend fun insertRecord(
        sensorValue: Float,
        actionTriggered: Boolean,
        triggerSource: String
    ) {

        val roundedSensorValue =
            (sensorValue * 100f)
                .roundToInt() / 100f

        val record =
            SensorRecord(
                timestamp = System.currentTimeMillis(),
                sensorValue = roundedSensorValue,
                actionTriggered = actionTriggered,
                triggerSource = triggerSource
            )

        withContext(Dispatchers.IO) {
            sensorDao.insert(record)
        }
    }

    // Очищення історії.
    suspend fun clearHistory() {
        withContext(Dispatchers.IO) {
            sensorDao.deleteAll()
        }
    }
}