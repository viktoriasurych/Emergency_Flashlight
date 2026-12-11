package com.example.emergency_flashlight.data.pending

import com.example.emergency_flashlight.cloud.SensorPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PendingCloudRepository(
    private val dao: PendingCloudDao
) {

    // Кількість невідправлених записів.
    val pendingCount = dao.observePendingCount()

    // Збереження звіту в локальну чергу.
    suspend fun savePending(payload: SensorPayload) =
        withContext(Dispatchers.IO) {
            dao.insert(
                PendingCloudRecord.fromPayload(payload)
            )
        }

    // Отримання невідправлених записів.
    suspend fun getAllPending() =
        withContext(Dispatchers.IO) {
            dao.getAllPending()
        }

    // Видалення після підтвердження Firebase.
    suspend fun deletePending(id: Long) =
        withContext(Dispatchers.IO) {
            dao.delete(id)
        }

    suspend fun getPendingCount() =
        withContext(Dispatchers.IO) {
            dao.getPendingCount()
        }

    fun toSensorPayload(record: PendingCloudRecord) =
        record.toPayload()

    suspend fun clearAll() =
        withContext(Dispatchers.IO) {
            dao.deleteAll()
        }
}