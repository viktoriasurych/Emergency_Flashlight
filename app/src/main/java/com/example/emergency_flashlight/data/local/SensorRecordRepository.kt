package com.example.emergency_flashlight.data.local

import androidx.room.withTransaction
import com.example.emergency_flashlight.cloud.SensorPayload
import com.example.emergency_flashlight.data.pending.PendingCloudRecord

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

import kotlin.math.roundToInt


// Клас для роботи з даними Room.
class SensorRecordRepository(
    private val sensorDao: SensorDao,
    private val database: SensorDatabase
) {

    // Останні 50 записів для графіка.
    val last50Records: Flow<List<SensorRecord>> =
        sensorDao.getLast50Records()


    // Запис виконується не в головному UI-потоці.
    suspend fun insertRecord(
        sensorValue: Float,
        actionTriggered: Boolean,
        triggerSource: String,
        activityLabel: String = "Waiting",
        activityConfidence: Float = 0f,
        critical: Boolean = false,
        lightOn: Boolean = false,
        timestamp: Long = System.currentTimeMillis()
    ) {

        // Округлюємо значення до двох знаків після коми.
        val roundedSensorValue =
            (sensorValue * 100f).roundToInt() / 100f

        val record = SensorRecord(
            timestamp = timestamp,
            sensorValue = roundedSensorValue,
            actionTriggered = actionTriggered,
            triggerSource = triggerSource,
            activityLabel = activityLabel,
            activityConfidence = activityConfidence,
            critical = critical,
            lightOn = lightOn
        )

        withContext(Dispatchers.IO) {

            database.withTransaction {

                sensorDao.insert(record)

                // ЛР7: залишаємо лише останні 1000 записів.
                sensorDao.deleteOldRecords()
            }
        }
    }


    // ЛР7: одночасно зберігаємо звіт у Room
    // та додаємо його до черги синхронізації.
    suspend fun saveReport(
        payload: SensorPayload,
        actionTriggered: Boolean
    ) {

        withContext(Dispatchers.IO) {

            // Транзакція гарантує виконання всіх операцій
            // або їх скасування у разі помилки.
            database.withTransaction {

                sensorDao.insert(
                    SensorRecord(
                        timestamp = payload.timestamp,
                        sensorValue =
                            (payload.value * 100f).roundToInt() / 100f,
                        actionTriggered = actionTriggered,
                        triggerSource = payload.triggerSource,
                        activityLabel = payload.activityLabel,
                        activityConfidence = payload.activityConfidence,
                        critical = payload.critical,
                        lightOn = payload.lightOn
                    )
                )

                database.pendingCloudDao().insert(
                    PendingCloudRecord.fromPayload(payload)
                )

                // ЛР7: обмежуємо розмір локальної історії.
                // Невідправлені звіти не видаляються.
                sensorDao.deleteOldRecords()
            }
        }
    }


    // Очищення історії.
    // Невідправлені звіти залишаються в черзі Firebase.
    suspend fun clearHistory() {

        withContext(Dispatchers.IO) {
            sensorDao.deleteAll()
        }
    }
}