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

    // Повертає останні 50 записів.
    @Query(
        """
        SELECT *
        FROM (
            SELECT *
            FROM sensor_records
            ORDER BY timestamp DESC, id DESC
            LIMIT 50
        )
        ORDER BY timestamp ASC, id ASC
        """
    )
    fun getLast50Records(): Flow<List<SensorRecord>>


    // ЛР7: обмеження розміру локальної історії.
    // Залишаємо лише останні 1000 записів.
    // Найстаріші записи видаляються.
    @Query(
        """
        DELETE FROM sensor_records
        WHERE id NOT IN (
            SELECT id
            FROM sensor_records
            ORDER BY timestamp DESC, id DESC
            LIMIT 1000
        )
        """
    )
    suspend fun deleteOldRecords()


    // Видаляє всі записи історії.
    @Query("DELETE FROM sensor_records")
    suspend fun deleteAll()
}