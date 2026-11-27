package com.example.emergency_flashlight.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SensorDao {

    // Додає новий запис у таблицю.
    @Insert
    suspend fun insert(record: SensorRecord)

    // Повертає останні 50 записів
    @Query(
        """
        SELECT *
        FROM (
            SELECT *
            FROM sensor_records
            ORDER BY timestamp DESC
            LIMIT 50
        )
        ORDER BY timestamp ASC
        """
    )
    fun getLast50Records(): Flow<List<SensorRecord>>


    // Видаляє всі записи
    @Query("DELETE FROM sensor_records")
    suspend fun deleteAll()
}