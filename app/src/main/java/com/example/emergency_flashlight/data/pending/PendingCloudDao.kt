package com.example.emergency_flashlight.data.pending

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingCloudDao {

    // Додавання запису до черги.
    @Insert
    suspend fun insert(record: PendingCloudRecord)

    // Отримання невідправлених записів.
    @Query(
        """
        SELECT * FROM pending_cloud_records
        ORDER BY timestamp ASC, id ASC
        LIMIT :limit
        """
    )
    suspend fun getAllPending(
        limit: Int = 50
    ): List<PendingCloudRecord>

    // Видалення після успішної синхронізації.
    @Query("DELETE FROM pending_cloud_records WHERE id = :id")
    suspend fun delete(id: Long)

    // Кількість невідправлених записів.
    @Query("SELECT COUNT(*) FROM pending_cloud_records")
    suspend fun getPendingCount(): Int

    // Автоматичне оновлення кількості записів для UI.
    @Query("SELECT COUNT(*) FROM pending_cloud_records")
    fun observePendingCount(): Flow<Int>

    // Очищення черги.
    @Query("DELETE FROM pending_cloud_records")
    suspend fun deleteAll()
}