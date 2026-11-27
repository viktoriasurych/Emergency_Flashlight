package com.example.emergency_flashlight.actuator

//вирішення чи потрібно активувати виконавчий пристрій.
class DecisionEngine( private val threshold: Float) {

    // Запам'ятовуємо, чи значення вже було вище порогу, щоб актуатор не спрацьовував багато разів підряд.
    private var wasAboveThreshold = false

    fun shouldActivate(sensorValue: Float): Boolean {

        // Перевіряємо, чи значення сенсора досягло порогу.
        val isAboveThreshold =
            sensorValue >= threshold

        // Спрацьовуємо тільки в момент переходу з нормального значення до критичного.
        val shouldActivate =
            isAboveThreshold && !wasAboveThreshold

        // Запам'ятовуємо поточний стан.
        wasAboveThreshold = isAboveThreshold

        return shouldActivate
    }
}