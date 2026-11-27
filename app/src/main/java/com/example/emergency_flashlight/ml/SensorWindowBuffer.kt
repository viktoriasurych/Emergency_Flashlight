package com.example.emergency_flashlight.ml

//зберігає останні виміри акселерометра (51)
class SensorWindowBuffer(

    private val windowSize: Int =
        ActivityClassifier.WINDOW_SIZE

) {

    private val buffer =
        ArrayDeque<FloatArray>()

    // Додає новий вимір акселерометра в буфер
    fun add(
        x: Float,
        y: Float,
        z: Float
    ) {

        // Якщо в буфері вже є 51 вимір, видаляємо найстаріший
        if (buffer.size >= windowSize) {
            buffer.removeFirst()
        }

        // Додаємо у кінець буфера
        buffer.addLast(
            floatArrayOf(
                x,
                y,
                z
            )
        )
    }

    // Перевіряє, чи вже зібрано потрібні 51 вимір для моделі
    fun isReady(): Boolean {
        return buffer.size == windowSize
    }

    // Повертає всі збережені виміри у вигляді масиву.
    fun getWindow(): Array<FloatArray> {
        return buffer.toTypedArray()
    }

    fun clear() {
        buffer.clear()
    }

    fun size(): Int {

        return buffer.size
    }
}