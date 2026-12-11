package com.example.emergency_flashlight.automation

import kotlin.math.sqrt

// ЛР7: фільтрація шумів акселерометра.
class SensorNoiseFilter {

    // Буфер останніх трьох вимірювань.
    private val buffer = ArrayDeque<FloatArray>()

    private var previousFiltered: FloatArray? = null

    fun filter(x: Float, y: Float, z: Float): Float {

        // Видаляємо найстаріше вимірювання.
        if (buffer.size >= 3) {
            buffer.removeFirst()
        }

        // Додаємо нове вимірювання.
        buffer.addLast(floatArrayOf(x, y, z))

        if (buffer.size < 3) {
            return 0f
        }

        // Медіанна фільтрація окремо для кожної осі.
        val filtered = FloatArray(3) { axis ->
            buffer.map { it[axis] }.sorted()[1]
        }

        val previous = previousFiltered

        previousFiltered = filtered

        if (previous == null) {
            return 0f
        }

        // Обчислюємо зміну прискорення.
        val deltaX = filtered[0] - previous[0]
        val deltaY = filtered[1] - previous[1]
        val deltaZ = filtered[2] - previous[2]

        // Повертаємо відфільтровану інтенсивність руху.
        return sqrt(
            deltaX * deltaX +
                    deltaY * deltaY +
                    deltaZ * deltaZ
        )
    }

    // Очищення буфера.
    fun reset() {
        buffer.clear()
        previousFiltered = null
    }
}