package com.example.emergency_flashlight.cloud

// Дані сенсора. структура одного запису сенсора
data class SensorPayload(
    val deviceId: String,
    val timestamp: Long,
    val value: Float, // інтенсивність
    val type: String, // accelerometer

    val x: Float,
    val y: Float,
    val z: Float
)