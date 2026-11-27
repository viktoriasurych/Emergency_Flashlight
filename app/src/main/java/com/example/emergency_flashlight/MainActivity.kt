package com.example.emergency_flashlight

import android.os.Bundle
import android.util.Log
import android.widget.Toast

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope

import com.example.emergency_flashlight.ui.AnalyticsScreen
import com.example.emergency_flashlight.ui.FlashlightScreen
import com.example.emergency_flashlight.ui.theme.Emergency_FlashlightTheme

import com.example.emergency_flashlight.ble.MockBleConnector

import com.example.emergency_flashlight.cloud.CloudSyncState
import com.example.emergency_flashlight.cloud.CloudSyncViewModel

import com.example.emergency_flashlight.actuator.DecisionEngine
import com.example.emergency_flashlight.actuator.SmartActuator
import com.example.emergency_flashlight.actuator.FirebaseControlListener

import com.example.emergency_flashlight.viewmodel.SensorViewModel

import com.example.emergency_flashlight.ml.ActivityClassifier
import com.example.emergency_flashlight.ml.SensorWindowBuffer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class MainActivity : ComponentActivity() {

    // Клас для роботи з акселерометром
    private lateinit var accelerometerSensor: AccelerometerSensor

    private lateinit var bleConnector: MockBleConnector

    // ViewModel для хмарної синхронізації.
    private lateinit var cloudViewModel: CloudSyncViewModel

    // ЛР5: ViewModel для локального збереження даних у Room.
    private lateinit var sensorViewModel: SensorViewModel

    // ЛР4: приймає рішення, чи треба активувати актуатор.
    private lateinit var decisionEngine: DecisionEngine

    // ЛР4: керує вібрацією та ліхтариком.
    private lateinit var smartActuator: SmartActuator

    // ЛР4: слухає дистанційні команди з Firebase.
    private lateinit var firebaseControlListener: FirebaseControlListener

    // ЛР6: TensorFlow Lite класифікатор.
    private lateinit var activityClassifier: ActivityClassifier

    // ЛР6: буфер останніх 51 вимірів X, Y, Z.
    private lateinit var sensorWindowBuffer: SensorWindowBuffer

    // ЛР6: поточний прогноз моделі.
    private val currentActivity =
        mutableStateOf("Waiting for data...")

    // ЛР6: впевненість моделі.
    private val activityConfidence =
        mutableFloatStateOf(0f)

    // ЛР6: захист від паралельного inference.
    private var isClassificationRunning =
        false

    // ЛР6: час останньої класифікації.
    private var lastClassificationTime =
        0L

    // ЛР6: класифікація двічі на секунду.
    private val classificationInterval =
        500L

    // ЛР6:
    // Потрібно, щоб одна й та сама аномалія
    // не перемикала ліхтарик кожні 500 мс.
    private var anomalyActive =
        false


    // Поточні значення акселерометра
    private val x = mutableFloatStateOf(0f)
    private val y = mutableFloatStateOf(0f)
    private val z = mutableFloatStateOf(0f)

    // Інтенсивність руху, яка відображається на екрані
    private val shakeIntensity = mutableFloatStateOf(0f)

    // ЛР5: Реальне поточне значення intensity.
    private var currentSensorIntensity = 0f

    // Віртуальний стан ліхтарика
    private val lightOn = mutableStateOf(false)

    // ЛР5: Визначає, який екран зараз відкритий.
    private val showAnalytics =
        mutableStateOf(false)

    // ЛР5: Останній стан, отриманий із Firebase.
    private var lastFirebaseStatus: Boolean? = null

    // До якого моменту затримуємо пікове значення інтенсивності
    private var intensityHoldUntil = 0L

    // Тривалість відображення пікового значення після струсу
    private val intensityHoldDuration = 1200L


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        // Створюємо ViewModel
        cloudViewModel =
            ViewModelProvider(this)[
                CloudSyncViewModel::class.java
            ]


        // ЛР5: створюємо ViewModel для Room.
        sensorViewModel =
            ViewModelProvider(this)[
                SensorViewModel::class.java
            ]


        // ЛР4: використовуємо той самий поріг, що і в ЛР1.
        decisionEngine =
            DecisionEngine(
                AccelerometerSensor.SHAKE_THRESHOLD
            )


        // ЛР4: сервіс для керування актуаторами.
        smartActuator =
            SmartActuator(this)


        // ЛР6: завантажуємо TensorFlow Lite модель.
        activityClassifier =
            ActivityClassifier(this)


        // ЛР6: створюємо буфер сенсорних значень.
        sensorWindowBuffer =
            SensorWindowBuffer()


        // ЛР4: отримуємо команди з Firebase.
        firebaseControlListener =
            FirebaseControlListener { status ->

                // Запам'ятовуємо попередній Firebase-стан.
                val previousFirebaseStatus =
                    lastFirebaseStatus


                // Змінюємо стан віртуальної лампи в UI.
                lightOn.value =
                    status


                // Пробуємо змінити стан фізичного ліхтарика.
                smartActuator.toggleFlashlight(
                    status
                )


                // ЛР5:
                // Початкове значення Firebase listener
                // не вважаємо новою командою.
                if (
                    previousFirebaseStatus != null &&
                    previousFirebaseStatus != status
                ) {

                    sensorViewModel.saveActuatorEvent(
                        sensorValue =
                            currentSensorIntensity,

                        actionTriggered =
                            status,

                        triggerSource =
                            if (status) {
                                "FIREBASE_ON"
                            } else {
                                "FIREBASE_OFF"
                            }
                    )
                }


                lastFirebaseStatus =
                    status
            }


        enableEdgeToEdge()


        // Створюємо об'єкт для роботи з акселерометром
        accelerometerSensor =
            AccelerometerSensor(this) { data ->

                // Оновлюємо значення X, Y, Z
                x.floatValue =
                    data.x

                y.floatValue =
                    data.y

                z.floatValue =
                    data.z


                // ЛР5: Зберігаємо актуальне значення intensity
                currentSensorIntensity =
                    data.intensity


                val currentTime =
                    System.currentTimeMillis()


                // ЛР6:
                // Додаємо X, Y, Z у буфер.
                sensorWindowBuffer.add(
                    x = data.x,
                    y = data.y,
                    z = data.z
                )


                // ЛР6:
                // Коли є 51 вимір,
                // передаємо вікно TensorFlow Lite моделі.
                if (
                    sensorWindowBuffer.isReady() &&
                    !isClassificationRunning &&
                    currentTime - lastClassificationTime >=
                    classificationInterval
                ) {

                    isClassificationRunning =
                        true

                    lastClassificationTime =
                        currentTime


                    val sensorWindow =
                        sensorWindowBuffer.getWindow()


                    // ЛР6:
                    // inference виконуємо не в UI-потоці.
                    lifecycleScope.launch(
                        Dispatchers.Default
                    ) {

                        try {

                            val result =
                                activityClassifier.classify(
                                    sensorWindow
                                )


                            withContext(
                                Dispatchers.Main
                            ) {

                                // Показуємо прогноз на екрані.
                                currentActivity.value =
                                    result.label

                                activityConfidence.floatValue =
                                    result.confidence


                                // ЛР6 + ЛР5:
                                // Якщо модель визначила Jogging
                                // з confidence >= 70%,
                                // записуємо дані в Room частіше.
                                val joggingDetected =
                                    result.label ==
                                            "Jogging" &&
                                            result.confidence >=
                                            0.70f


                                sensorViewModel.setFastSaveMode(
                                    joggingDetected
                                )


                                // ЛР6 + ЛР4:
                                // Якщо максимальна впевненість
                                // моделі нижча за 45%,
                                // вважаємо стан аномальним.
                                val anomalyDetected =
                                    result.confidence <
                                            0.45f


                                // НОВА аномалія:
                                // перемикаємо поточний стан актуатора.
                                if (
                                    anomalyDetected &&
                                    !anomalyActive
                                ) {

                                    anomalyActive =
                                        true


                                    // Вібрація.
                                    smartActuator.triggerAlarm()


                                    // Перемикаємо стан ліхтарика:
                                    // OFF -> ON або ON -> OFF.
                                    val newLightState =
                                        !lightOn.value


                                    lightOn.value =
                                        newLightState


                                    smartActuator.toggleFlashlight(
                                        newLightState
                                    )


                                    // Зберігаємо AI-подію в Room.
                                    sensorViewModel.saveActuatorEvent(
                                        sensorValue =
                                            currentSensorIntensity,

                                        actionTriggered =
                                            newLightState,

                                        triggerSource =
                                            if (newLightState) {
                                                "AI_ANOMALY_ON"
                                            } else {
                                                "AI_ANOMALY_OFF"
                                            }
                                    )
                                }


                                // Коли аномалія закінчилась,
                                // дозволяємо наступній новій аномалії
                                // знову перемкнути актуатор.
                                if (!anomalyDetected) {

                                    anomalyActive =
                                        false
                                }
                            }


                        } catch (exception: Exception) {

                            Log.e(
                                "AI_CLASSIFIER",
                                "Classification error",
                                exception
                            )


                        } finally {

                            withContext(
                                Dispatchers.Main
                            ) {

                                isClassificationRunning =
                                    false
                            }
                        }
                    }
                }


                // ЛР4: DecisionEngine перевіряє,
                // чи відбувся новий перехід через поріг.
                val shouldToggle =
                    decisionEngine.shouldActivate(
                        data.intensity
                    )


                // За замовчуванням це
                // звичайне сенсорне вимірювання.
                var sensorTriggerSource =
                    "NONE"


                // Для звичайного сенсорного запису
                // актуатор не змінював свій стан.
                var sensorActionTriggered =
                    false


                if (shouldToggle) {

                    // Вібрація при кожному новому
                    // зафіксованому різкому русі.
                    smartActuator.triggerAlarm()


                    // ЛР4: Кожен новий різкий рух
                    // перемикає стан ліхтарика.
                    val newLightState =
                        !lightOn.value


                    lightOn.value =
                        newLightState


                    // Змінюємо стан фізичного ліхтарика.
                    smartActuator.toggleFlashlight(
                        newLightState
                    )


                    // ЛР5:
                    // actionTriggered показує
                    // фактичний новий стан актуатора.
                    sensorActionTriggered =
                        newLightState


                    // ЛР5:
                    // Запам'ятовуємо,
                    // який саме стан встановив сенсор.
                    sensorTriggerSource =
                        if (newLightState) {
                            "SENSOR_ON"
                        } else {
                            "SENSOR_OFF"
                        }
                }


                // ЛР5:
                sensorViewModel.saveSensorReading(
                    sensorValue =
                        data.intensity,

                    actionTriggered =
                        sensorActionTriggered,

                    triggerSource =
                        sensorTriggerSource
                )


                if (data.shakeDetected) {

                    // Після виявлення струсу
                    // залишаємо його пікове значення.
                    shakeIntensity.floatValue =
                        data.intensity


                    intensityHoldUntil =
                        currentTime +
                                intensityHoldDuration


                    // ЛР3: відправляємо дані
                    // тільки при зафіксованому струсі.
                    cloudViewModel.sendSensorData(
                        x = data.x,
                        y = data.y,
                        z = data.z,
                        intensity = data.intensity
                    )


                } else if (
                    currentTime >=
                    intensityHoldUntil
                ) {

                    // Після завершення затримки
                    // знову показуємо поточну
                    // інтенсивність руху.
                    shakeIntensity.floatValue =
                        data.intensity
                }
            }


        bleConnector =
            MockBleConnector()


        // Відображаємо інтерфейс застосунку
        setContent {

            Emergency_FlashlightTheme {

                val bleState =
                    bleConnector
                        .connectionState
                        .collectAsState()


                val bleDevices =
                    bleConnector
                        .devices
                        .collectAsState()


                val bleLogs =
                    bleConnector
                        .logs
                        .collectAsState()


                // ЛР3: стан синхранізації
                val cloudSyncState =
                    cloudViewModel
                        .syncState
                        .collectAsState()


                // ЛР5: Останні 50 записів із Room.
                val sensorRecords =
                    sensorViewModel
                        .records
                        .collectAsState()


                val context =
                    LocalContext.current


                // Якщо інтернет зник —
                // показуємо повідомлення.
                LaunchedEffect(
                    cloudSyncState.value
                ) {

                    if (
                        cloudSyncState.value ==
                        CloudSyncState.PENDING
                    ) {

                        Toast.makeText(
                            context,
                            "No internet. Data pending.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }


                // ЛР5: назад з аналіза
                BackHandler(
                    enabled =
                        showAnalytics.value
                ) {

                    showAnalytics.value =
                        false
                }


                // ЛР5:
                // Перемикання між основним
                // екраном та Analytics.
                if (showAnalytics.value) {

                    AnalyticsScreen(
                        records =
                            sensorRecords.value,

                        onBack = {

                            showAnalytics.value =
                                false
                        },

                        onClearHistory = {

                            sensorViewModel.clearHistory()
                        }
                    )


                } else {

                    FlashlightScreen(
                        x = x.floatValue,
                        y = y.floatValue,
                        z = z.floatValue,

                        intensity =
                            shakeIntensity.floatValue,

                        threshold =
                            AccelerometerSensor.SHAKE_THRESHOLD,

                        lightOn =
                            lightOn.value,


                        // ЛР6
                        currentActivity =
                            currentActivity.value,

                        activityConfidence =
                            activityConfidence.floatValue,


                        // ЛР3
                        cloudSyncState =
                            cloudSyncState.value,


                        // ЛР4:
                        // кнопочкою ввімкнення актуатора.
                        onManualLightOn = {

                            lightOn.value =
                                true


                            smartActuator.toggleFlashlight(
                                true
                            )


                            smartActuator.triggerAlarm()


                            // ЛР5:
                            // Зберігаємо ручне ввімкнення.
                            sensorViewModel.saveActuatorEvent(
                                sensorValue =
                                    currentSensorIntensity,

                                actionTriggered =
                                    true,

                                triggerSource =
                                    "MANUAL_ON"
                            )
                        },


                        // ЛР4:
                        // кнопочкою вимкнення актуатора.
                        onManualLightOff = {

                            lightOn.value =
                                false


                            smartActuator.toggleFlashlight(
                                false
                            )


                            // ЛР5:
                            // Зберігаємо ручне вимкнення.
                            sensorViewModel.saveActuatorEvent(
                                sensorValue =
                                    currentSensorIntensity,

                                actionTriggered =
                                    false,

                                triggerSource =
                                    "MANUAL_OFF"
                            )
                        },


                        // ЛР5:
                        // Відкриваємо Analytics.
                        onOpenAnalytics = {

                            showAnalytics.value =
                                true
                        },


                        bleState =
                            bleState.value,

                        bleDevices =
                            bleDevices.value,

                        bleLogs =
                            bleLogs.value,


                        onSearchBleDevices = {

                            bleConnector.startScan()
                        },


                        onConnectBleDevice = {

                            bleConnector.connect()
                        },


                        onDisconnectBle = {

                            bleConnector.disconnect()
                        },


                        onSendBleData = {

                            val command =
                                if (lightOn.value) {
                                    "LIGHT_ON"
                                } else {
                                    "LIGHT_OFF"
                                }


                            bleConnector.sendData(
                                command
                            )
                        }
                    )
                }
            }
        }
    }


    override fun onResume() {
        super.onResume()


        // Починаємо зчитування даних,
        // коли застосунок активний.
        accelerometerSensor.startListening()


        // ЛР4:
        // починаємо слухати Firebase.
        firebaseControlListener.startListening()
    }


    override fun onPause() {

        // Припиняємо зчитування,
        // коли застосунок переходить у фон.
        accelerometerSensor.stopListening()


        // ЛР4:
        // припиняємо слухати Firebase.
        firebaseControlListener.stopListening()


        super.onPause()
    }


    override fun onDestroy() {

        bleConnector.close()


        // ЛР6:
        // звільняємо TensorFlow Lite Interpreter.
        if (::activityClassifier.isInitialized) {

            activityClassifier.close()
        }


        super.onDestroy()
    }
}