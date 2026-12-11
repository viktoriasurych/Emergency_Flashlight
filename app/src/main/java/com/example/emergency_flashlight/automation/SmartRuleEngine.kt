package com.example.emergency_flashlight.automation

// ЛР7: логіка користувацьких сценаріїв автоматизації.
class SmartRuleEngine {

    // Запам'ятовуємо, чи правило вже спрацювало.
    private var wasAboveThreshold = false

    fun shouldTrigger(
        x: Float,
        enabled: Boolean,
        threshold: Float
    ): Boolean {

        // Якщо сценарій вимкнений — нічого не робимо.
        if (!enabled) {
            reset()
            return false
        }

        // Перевіряємо задану користувачем умову.
        val isAboveThreshold = x > threshold

        // Спрацьовуємо тільки при переході через поріг.
        val shouldTrigger =
            isAboveThreshold && !wasAboveThreshold

        wasAboveThreshold = isAboveThreshold

        return shouldTrigger
    }

    // Скидання стану правила.
    fun reset() {
        wasAboveThreshold = false
    }
}