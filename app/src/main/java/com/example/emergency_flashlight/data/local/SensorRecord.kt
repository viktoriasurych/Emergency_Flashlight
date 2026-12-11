package com.example.emergency_flashlight.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey


@Entity(tableName = "sensor_records") // таблиця
data class SensorRecord(

    // Room генерує id автоматично.
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // Час створення запису у мілісекундах.
    val timestamp: Long,

    // Значення інтенсивності руху з акселерометра.
    val sensorValue: Float,

    // Стан актуатора після події.
    val actionTriggered: Boolean,

    // Джерело спрацювання актуатора.
    val triggerSource: String,

    // ЛР7: стан, визначений ML-моделлю.
    @ColumnInfo(defaultValue = "'Waiting'")
    val activityLabel: String = "Waiting",

    // ЛР7: впевненість моделі.
    @ColumnInfo(defaultValue = "0")
    val activityConfidence: Float = 0f,

    // ЛР7: чи є стан критичним.
    @ColumnInfo(defaultValue = "0")
    val critical: Boolean = false,

    // ЛР7: поточний стан ліхтарика.
    @ColumnInfo(defaultValue = "0")
    val lightOn: Boolean = false
)