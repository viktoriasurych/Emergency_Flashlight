package com.example.emergency_flashlight.cloud

import java.util.UUID

// Структура даних для відправлення у Firebase.
data class SensorPayload(

    val deviceId: String = "emergency-flashlight-01",

    val timestamp: Long,

    val value: Float, // інтенсивність

    val type: String = "accelerometer",

    val x: Float,
    val y: Float,
    val z: Float,

    // ЛР7: результат класифікації ML.
    val activityLabel: String = "Waiting",

    val activityConfidence: Float = 0f,

    // ЛР7: стан системи та актуатора.
    val critical: Boolean = false,

    val lightOn: Boolean = false,

    val triggerSource: String = "NONE",

    // Унікальний ключ для запобігання дублюванню
    // записів при повторній синхронізації.
    val syncKey: String = UUID.randomUUID().toString()
)