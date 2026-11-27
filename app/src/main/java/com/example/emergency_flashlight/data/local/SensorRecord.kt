package com.example.emergency_flashlight.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey


@Entity(tableName = "sensor_records") //таблиця
data class SensorRecord( // Один запис у локальній бд

    // Room генерує id автоматично.
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long,  // Час створення запису у мілісекундах.
    val sensorValue: Float, // Значення інтенсивності руху з акселерометра.
    val actionTriggered: Boolean, // true, якщо в цей момент було активовано актуатор.
    val triggerSource: String // NONE, SENSOR, MANUAL або FIREBASE.
)