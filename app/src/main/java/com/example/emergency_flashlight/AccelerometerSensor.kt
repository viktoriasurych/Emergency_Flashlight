    package com.example.emergency_flashlight
    
    import android.content.Context
    import android.hardware.Sensor
    import android.hardware.SensorEvent
    import android.hardware.SensorEventListener
    import android.hardware.SensorManager
    import kotlin.math.sqrt
    
    
    // Дані, які акселерометр передає в MainActivity
    data class AccelerometerData(
        val x: Float,
        val y: Float,
        val z: Float,
        val intensity: Float,
        val shakeDetected: Boolean
    )
    
    class AccelerometerSensor(
        context: Context,
    
        // Викликається кожного разу, коли надходять нові дані з акселерометра
        private val onDataChanged: (AccelerometerData) -> Unit
    
    ) : SensorEventListener {
    
        // Системний сервіс Android для роботи із сенсорами
        private val sensorManager =
            context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    
    
        // Отримуємо акселерометр пристрою
        private val accelerometer =
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    
    
        // Попередні значення X, Y, Z.
        // Вони потрібні, щоб визначити, наскільки різко змінився рух телефона.
        private var previousX = 0f
        private var previousY = 0f
        private var previousZ = 0f
    
        // Під час першого вимірювання ще немає попередніх значень.
        private var firstReading = true
    
        // Час останнього зафіксованого струсу.
        private var lastShakeTime = 0L
    
        // Показує, що один струс уже зараз обробляється.
        private var shakeInProgress = false
    
        companion object {
    
            // Порогове значення для визначення струсу.
            const val SHAKE_THRESHOLD = 7f
    
            // Мінімальний проміжок між двома окремими струсами у мілісекундах.
            private const val SHAKE_COOLDOWN = 1000L
        }
    
        // Починаємо отримувати дані з акселерометра. onResume() у MainActivity.
        fun startListening() {
    
            firstReading = true
            shakeInProgress = false
    
            accelerometer?.let { sensor ->
    
                sensorManager.registerListener(
                    this,
                    sensor,
                    SensorManager.SENSOR_DELAY_NORMAL
                )
            }
        }
    
    
        // Припиняємо отримувати дані з акселерометра. onPause() у MainActivity,
        fun stopListening() {
    
            sensorManager.unregisterListener(this)
        }
    
    
        // Android автоматично викликає цей метод, коли акселерометр отримує нові значення.
        override fun onSensorChanged(event: SensorEvent?) {
    
            // Перевіряємо, що отримана подія належить саме акселерометру.
            if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) {
                return
            }
    
            // Поточні значення прискорення по трьох осях.
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
    
            // Під час першого вимірювання лише запам'ятовуємо значення.
            if (firstReading) {
    
                previousX = x
                previousY = y
                previousZ = z
    
                firstReading = false
    
                onDataChanged(
                    AccelerometerData(
                        x = x,
                        y = y,
                        z = z,
                        intensity = 0f,
                        shakeDetected = false
                    )
                )
    
                return
            }
    
            // Зміна прискорення відносно попереднього вимірювання.
            val deltaX = x - previousX
            val deltaY = y - previousY
            val deltaZ = z - previousZ
    
            // Загальна інтенсивність зміни руху.
            val intensity = sqrt(
                deltaX * deltaX +
                        deltaY * deltaY +
                        deltaZ * deltaZ
            )
    
            val currentTime = System.currentTimeMillis()
    
            var shakeDetected = false
    
    
            // Новий струс фіксуємо тільки один раз:
            // 1. інтенсивність перевищила поріг
            // 2. попередній струс уже завершився
            // 3. після попереднього струсу минула хоча б секунда.
            if (
                intensity >= SHAKE_THRESHOLD &&
                !shakeInProgress &&
                currentTime - lastShakeTime >= SHAKE_COOLDOWN
            ) {
                shakeDetected = true
                shakeInProgress = true
                lastShakeTime = currentTime
            }
    
    
            // Коли рух достатньо ослаб, вважаємо попередній струс завершеним.
            // Після цього можна буде зафіксувати наступний окремий струс.
            if (intensity < SHAKE_THRESHOLD * 0.5f) {
                shakeInProgress = false
            }
    
    
            // Передаємо актуальні дані у MainActivity.
            onDataChanged(
                AccelerometerData(
                    x = x,
                    y = y,
                    z = z,
                    intensity = intensity,
                    shakeDetected = shakeDetected
                )
            )
    
            // Поточні значення стають попередніми для наступного вимірювання.
            previousX = x
            previousY = y
            previousZ = z
        }
    
    
        override fun onAccuracyChanged(
            sensor: Sensor?,
            accuracy: Int
        ) {
        }
    }