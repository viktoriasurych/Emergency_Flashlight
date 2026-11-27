package com.example.emergency_flashlight.ml

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class ClassificationResult(
    val label: String,
    val confidence: Float
)

// працює з нейромережею і передає їй дані акселерометра для класифікації руху
class ActivityClassifier(
    context: Context
) {

    // завантажує та запускає нейромережеву модель.
    private val interpreter: Interpreter =
        Interpreter(
            loadModelFile(context)
        )

    private val labels =
        listOf(
            "Downstairs",
            "Jogging",
            "Sitting",
            "Standing",
            "Upstairs",
            "Walking"
        )


    // Отримує останні 51 вимір акселерометра (X, Y та Z)
    fun classify(
        sensorWindow: Array<FloatArray>
    ): ClassificationResult {

        require(
            sensorWindow.size ==
                    WINDOW_SIZE
        ) {
            "Sensor window must contain " +
                    "$WINDOW_SIZE measurements"
        }

        val normalizedWindow =
            normalizeWindow(
                sensorWindow
            )


        // Формуємо вхідний тензор моделі
        // Розмір: [1, 51, 3]
        // 1  — один набір даних
        // 51 — кількість вимірів
        // 3  — осі X, Y, Z
        val input =
            Array(1) {

                Array(
                    WINDOW_SIZE
                ) {

                    FloatArray(
                        AXIS_COUNT
                    )
                }
            }


        // Переносимо нормалізовані X, Y, Z у вхідний тензор
        for (
        i in 0 until WINDOW_SIZE
        ) {
            // X
            input[0][i][0] =
                normalizedWindow[i][0]
            // Y
            input[0][i][1] =
                normalizedWindow[i][1]
            // Z
            input[0][i][2] =
                normalizedWindow[i][2]
        }

        // Створюємо вихідний масив
        val output =
            Array(1) {
                FloatArray(
                    labels.size
                )
            }

        // запуск моделі
        interpreter.run(
            input,
            output
        )

        // масив ймовірностей
        val probabilities =
            output[0]

        // Початково вважаємо, що найкращий клас має індекс 0.
        var bestIndex =
            0

        // Перебираємо всі ймовірності та знаходимо найбільшу
        for (
        i in probabilities.indices
        ) {
            if (
                probabilities[i] >
                probabilities[bestIndex]
            ) {
                bestIndex =
                    i
            }
        }

        // Повертаємо назву найбільш ймовірного класу та його confidence.
        return ClassificationResult(
            label =
                labels[bestIndex],
            confidence =
                probabilities[bestIndex]
        )
    }

    // Нормалізація даних
    // Для кожної осі X, Y, Z окремо обчислюємо середнє значення та стандартне відхилення
    private fun normalizeWindow(
        window: Array<FloatArray>
    ): Array<FloatArray> {

        val result =
            Array(
                WINDOW_SIZE
            ) {
                FloatArray(
                    AXIS_COUNT
                )
            }

        for (
        axis in 0 until AXIS_COUNT
        ) {

            var sum =
                0f

            // Знаходимо суму всіх значень поточної осі
            for (
            i in 0 until WINDOW_SIZE
            ) {
                sum +=
                    window[i][axis]
            }

            // Обчислюємо середнє значення.
            val mean =
                sum / WINDOW_SIZE

            var squaredDifferenceSum =
                0f

            // Обчислюємо суму квадратів відхилень від середнього
            for (
            i in 0 until WINDOW_SIZE
            ) {

                val difference =
                    window[i][axis] -
                            mean

                squaredDifferenceSum +=
                    difference *
                            difference
            }

            // Обчислюємо стандартне відхилення
            val standardDeviation =
                kotlin.math.sqrt(
                    squaredDifferenceSum /
                            WINDOW_SIZE
                )

            // Нормалізуємо кожне значення
            for (
            i in 0 until WINDOW_SIZE
            ) {

                result[i][axis] =

                    if (
                        standardDeviation >
                        0f
                    ) {
                        (
                                window[i][axis] -
                                        mean
                                ) /
                                standardDeviation

                    } else {

                        // Якщо всі значення однакові і стандартне відхилення = 0, просто віднімаємо середнє.
                        window[i][axis] -
                                mean
                    }
            }
        }

        return result
    }

    private fun loadModelFile(
        context: Context
    ): MappedByteBuffer {

        val fileDescriptor =
            context.assets.openFd(
                MODEL_FILE
            )

        // Створюємо потік читання файлу
        val inputStream =
            FileInputStream(
                fileDescriptor
                    .fileDescriptor
            )

        // Отримуємо файловий канал
        val fileChannel =
            inputStream.channel

        // Завантажуємо модель у пам'ять тільки для читання
        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            fileDescriptor.startOffset,
            fileDescriptor.declaredLength
        )
    }

    // Закриває Interpreter та звільняє його ресурси
    fun close() {

        interpreter.close()
    }

    companion object {
        // Модель очікує 51 послідовний вимір.
        const val WINDOW_SIZE = 51

        // Кожен вимір має 3 значення: X, Y та Z
        const val AXIS_COUNT = 3

        // Назва файлу
        private const val MODEL_FILE = "model_fp32.tflite"
    }
}