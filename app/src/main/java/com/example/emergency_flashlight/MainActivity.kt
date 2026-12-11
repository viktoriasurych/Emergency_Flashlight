package com.example.emergency_flashlight

import android.os.Bundle
import android.os.SystemClock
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

import com.example.emergency_flashlight.ble.BleConnectionState
import com.example.emergency_flashlight.ble.MockBleConnector

import com.example.emergency_flashlight.cloud.CloudSyncState
import com.example.emergency_flashlight.cloud.CloudSyncViewModel
import com.example.emergency_flashlight.cloud.CloudSyncViewModelFactory
import com.example.emergency_flashlight.cloud.SensorPayload

import com.example.emergency_flashlight.actuator.DecisionEngine
import com.example.emergency_flashlight.actuator.SmartActuator
import com.example.emergency_flashlight.actuator.FirebaseControlListener

import com.example.emergency_flashlight.viewmodel.SensorViewModel
import com.example.emergency_flashlight.viewmodel.SensorViewModelFactory

import com.example.emergency_flashlight.ml.ActivityClassifier
import com.example.emergency_flashlight.ml.SensorWindowBuffer

import com.example.emergency_flashlight.automation.SensorNoiseFilter
import com.example.emergency_flashlight.automation.SmartRuleEngine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    // Клас для роботи з акселерометром.
    private lateinit var accelerometerSensor: AccelerometerSensor

    private lateinit var bleConnector: MockBleConnector

    // ViewModel для хмарної синхронізації.
    private lateinit var cloudViewModel: CloudSyncViewModel

    // ЛР5: ViewModel для локального збереження в Room.
    private lateinit var sensorViewModel: SensorViewModel

    // ЛР4: приймає рішення, чи треба активувати актуатор.
    private lateinit var decisionEngine: DecisionEngine

    // ЛР4: керує вібрацією та ліхтариком.
    private lateinit var smartActuator: SmartActuator

    // ЛР4: слухає дистанційні команди з Firebase.
    private lateinit var firebaseControlListener: FirebaseControlListener

    // ЛР6: TensorFlow Lite класифікатор.
    private var activityClassifier: ActivityClassifier? = null

    // ЛР6: буфер останніх 51 вимірів X, Y, Z.
    private val sensorWindowBuffer = SensorWindowBuffer()

    // ЛР6: поточний прогноз моделі.
    private val currentActivity =
        mutableStateOf("Waiting for data...")

    // ЛР6: впевненість моделі.
    private val activityConfidence =
        mutableFloatStateOf(0f)

    // ЛР6: захист від паралельного inference.
    private var classificationJob: Job? = null

    // ЛР6: час останньої класифікації.
    private var lastClassificationTime = 0L

    // ЛР6: класифікація двічі на секунду.
    private val classificationInterval = 500L

    // ЛР6: одна й та сама аномалія
    // не повинна перемикати ліхтарик багато разів.
    private var anomalyActive = false

    // Поточні значення акселерометра.
    private val x = mutableFloatStateOf(0f)
    private val y = mutableFloatStateOf(0f)
    private val z = mutableFloatStateOf(0f)

    // Інтенсивність руху, яка відображається на екрані.
    private val shakeIntensity = mutableFloatStateOf(0f)

    // ЛР5: реальне поточне значення intensity.
    private var currentSensorIntensity = 0f
    private var rawSensorIntensity = 0f

    // Віртуальний стан ліхтарика.
    private val lightOn = mutableStateOf(false)

    // ЛР5: визначає, який екран зараз відкритий.
    private val showAnalytics = mutableStateOf(false)

    // ЛР5: останній стан, отриманий із Firebase.
    private var lastFirebaseStatus: Boolean? = null

    // До якого моменту затримуємо пікове значення інтенсивності.
    private var intensityHoldUntil = 0L

    // Тривалість відображення пікового значення після струсу.
    private val intensityHoldDuration = 1200L

    // ЛР7: фільтрація шумів сенсора.
    private val noiseFilter = SensorNoiseFilter()

    // ЛР7: користувацькі правила автоматизації.
    private val smartRuleEngine = SmartRuleEngine()

    private val smartRuleEnabled = mutableStateOf(false)

    private val smartRuleThreshold = mutableFloatStateOf(10f)

    // Кілька послідовних вимірювань для підтвердження правила.
    private var ruleHighSamples = 0

    // ЛР7: поточний стан системи.
    private val systemCritical = mutableStateOf(false)

    private var lastMotionTime: Long? = null

    private var criticalUntil = 0L

    // Захист від подвійного автоматичного перемикання.
    private var lastAutomaticToggleTime: Long? = null

    // Час останнього звіту.
    private var lastReportTime = 0L

    private var lastReportedActivity: String? = null

    private var lastReportedCritical: Boolean? = null

    // ЛР7: обмеження частоти звітів при зміні прогнозу.
    // Якщо стан не змінюється, нові звіти не створюємо.
    private val reportInterval = 10000L

    // ЛР7: команда BLE, яка очікує готовності пристрою.
    private var pendingBleCommand: String? = null

    // ЛР7: налаштування користувацького сценарію.
    private val rulePreferences by lazy {
        getSharedPreferences(
            "smart_scenario",
            MODE_PRIVATE
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        // ЛР7: Manual Dependency Injection.
        val container =
            (application as EmergencyFlashlightApplication)
                .container

        // Створюємо ViewModel для хмарної синхронізації.
        cloudViewModel =
            ViewModelProvider(
                this,
                CloudSyncViewModelFactory(
                    application,
                    container.sensorRepository
                )
            )[CloudSyncViewModel::class.java]

        // ЛР5: створюємо ViewModel для Room.
        sensorViewModel =
            ViewModelProvider(
                this,
                SensorViewModelFactory(
                    container.sensorRecordRepository
                )
            )[SensorViewModel::class.java]

        // ЛР4: використовуємо той самий поріг, що і в ЛР1.
        decisionEngine =
            DecisionEngine(
                AccelerometerSensor.SHAKE_THRESHOLD
            )

        // ЛР4: сервіс керування актуаторами.
        smartActuator =
            SmartActuator(this)

        // ЛР2: створюємо BLE-мок.
        bleConnector =
            MockBleConnector()

        // ЛР7: надсилаємо команду, яка очікувала,
        // після встановлення BLE-з'єднання.
        lifecycleScope.launch {

            bleConnector.connectionState.collect { state ->

                if (state == BleConnectionState.CONNECTED) {

                    flushBleCommand()
                }
            }
        }

        // ЛР7: відновлюємо налаштування користувацького правила.
        smartRuleEnabled.value =
            rulePreferences.getBoolean(
                "enabled",
                false
            )

        smartRuleThreshold.floatValue =
            rulePreferences.getFloat(
                "threshold",
                10f
            ).coerceIn(1f, 20f)

        // ЛР6: завантажуємо TensorFlow Lite модель.
        try {

            activityClassifier =
                ActivityClassifier(this)

        } catch (e: Exception) {

            // Якщо модель не завантажилась,
            // ручне керування продовжує працювати.
            currentActivity.value =
                "Model unavailable"

            Log.e(
                "AI_CLASSIFIER",
                "Cannot load model",
                e
            )
        }

        // ЛР4: отримуємо команди з Firebase.
        firebaseControlListener =
            FirebaseControlListener { status ->

                val previousFirebaseStatus =
                    lastFirebaseStatus

                // Змінюємо стан віртуального
                // та фізичного ліхтарика.
                setLightState(status)

                // Початкове значення Firebase listener
                // не вважаємо новою командою.
                if (
                    previousFirebaseStatus != null &&
                    previousFirebaseStatus != status
                ) {

                    reportSystem(
                        source = if (status) {
                            "FIREBASE_ON"
                        } else {
                            "FIREBASE_OFF"
                        },
                        actionTriggered = status
                    )
                }

                lastFirebaseStatus = status
            }

        enableEdgeToEdge()

        // Створюємо об'єкт для роботи з акселерометром.
        accelerometerSensor =
            AccelerometerSensor(this) { data ->

                processSensorData(data)
            }

        // Відображаємо інтерфейс застосунку.
        setContent {

            Emergency_FlashlightTheme {

                val bleState =
                    bleConnector.connectionState.collectAsState()

                val bleDevices =
                    bleConnector.devices.collectAsState()

                val bleLogs =
                    bleConnector.logs.collectAsState()

                // ЛР3: стан синхронізації.
                val cloudSyncState =
                    cloudViewModel.syncState.collectAsState()

                // ЛР5: останні 50 записів із Room.
                val sensorRecords =
                    sensorViewModel.records.collectAsState()

                // ЛР7: кількість невідправлених записів.
                val pendingCount =
                    cloudViewModel.pendingCount.collectAsState()

                // ЛР7: помилки локальної БД.
                val storageError =
                    sensorViewModel.storageError.collectAsState()

                val context =
                    LocalContext.current

                // Якщо інтернет зник —
                // показуємо повідомлення.
                LaunchedEffect(cloudSyncState.value) {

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

                // ЛР7: повідомлення про помилку збереження.
                LaunchedEffect(storageError.value) {

                    storageError.value?.let { message ->

                        Toast.makeText(
                            context,
                            message,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                // ЛР5: повернення з Analytics.
                BackHandler(
                    enabled = showAnalytics.value
                ) {

                    showAnalytics.value = false
                }

                // ЛР5: перемикання між основним екраном
                // та екраном Analytics.
                if (showAnalytics.value) {

                    AnalyticsScreen(
                        records = sensorRecords.value,

                        onBack = {

                            showAnalytics.value = false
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

                        // ЛР6: поточний прогноз моделі.
                        currentActivity =
                            currentActivity.value,

                        activityConfidence =
                            activityConfidence.floatValue,

                        // ЛР3: стан хмарної синхронізації.
                        cloudSyncState =
                            cloudSyncState.value,

                        // ЛР4: ручне ввімкнення актуатора.
                        onManualLightOn = {

                            setLightState(true)

                            smartActuator.triggerAlarm()

                            reportSystem(
                                source = "MANUAL_ON",
                                actionTriggered = true
                            )
                        },

                        // ЛР4: ручне вимкнення актуатора.
                        onManualLightOff = {

                            setLightState(false)

                            reportSystem(
                                source = "MANUAL_OFF",
                                actionTriggered = false
                            )
                        },

                        // ЛР5: відкриваємо Analytics.
                        onOpenAnalytics = {

                            showAnalytics.value = true
                        },

                        bleState = bleState.value,
                        bleDevices = bleDevices.value,
                        bleLogs = bleLogs.value,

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

                            sendBleLightState()
                        },

                        // ЛР7: Dashboard.
                        recentRecords =
                            sensorRecords.value,

                        pendingCloudCount =
                            pendingCount.value,

                        systemCritical =
                            systemCritical.value,

                        storageError =
                            storageError.value,

                        // ЛР7: налаштування Smart Scenario.
                        smartRuleEnabled =
                            smartRuleEnabled.value,

                        smartRuleThreshold =
                            smartRuleThreshold.floatValue,

                        onSmartRuleEnabledChange = { enabled ->

                            smartRuleEnabled.value = enabled

                            smartRuleEngine.reset()

                            ruleHighSamples = 0

                            saveRuleSettings()
                        },

                        onSmartRuleThresholdChange = { threshold ->

                            smartRuleThreshold.floatValue = threshold

                            smartRuleEngine.reset()

                            ruleHighSamples = 0

                            saveRuleSettings()
                        }
                    )
                }
            }
        }
    }

    // ЛР7: обробка нових сенсорних даних.
    private fun processSensorData(
        data: AccelerometerData
    ) {

        // Оновлюємо значення X, Y, Z.
        x.floatValue = data.x
        y.floatValue = data.y
        z.floatValue = data.z

        rawSensorIntensity = data.intensity

        val currentTime =
            SystemClock.elapsedRealtime()

        // ЛР7: фільтрація шумів акселерометра.
        val filteredIntensity =
            noiseFilter.filter(
                data.x,
                data.y,
                data.z
            )

        currentSensorIntensity = filteredIntensity

        // Запам'ятовуємо час реального руху.
        if (filteredIntensity >= 1f) {

            lastMotionTime = currentTime
        }

        // ЛР4: DecisionEngine перевіряє,
        // чи відбувся новий перехід через поріг.
        val shouldToggle =
            decisionEngine.shouldActivate(
                filteredIntensity
            )

        if (shouldToggle) {

            criticalUntil =
                currentTime + intensityHoldDuration

            systemCritical.value = true

            // Після виявлення струсу
            // залишаємо його пікове значення.
            shakeIntensity.floatValue =
                filteredIntensity

            intensityHoldUntil =
                currentTime + intensityHoldDuration

            // Кожен новий підтверджений струс
            // перемикає стан ліхтарика.
            if (canToggleAutomatically(currentTime)) {

                toggleAutomatically(
                    source = "SENSOR",
                    currentTime = currentTime
                )
            }

        } else if (
            currentTime >= intensityHoldUntil
        ) {

            // Після завершення затримки
            // знову показуємо поточну інтенсивність.
            shakeIntensity.floatValue =
                filteredIntensity
        }

        // ЛР7: критичний стан —
        // підтверджений струс або активна AI-аномалія.
        systemCritical.value =
            currentTime < criticalUntil || anomalyActive

        // ЛР7: перевіряємо користувацький сценарій.
        processSmartRule(data.x)

        // ЛР5: зберігаємо сенсорні значення для графіка.
        // Події актуатора зберігаються окремо.
        sensorViewModel.saveSensorReading(
            sensorValue = data.intensity,
            actionTriggered = false,
            triggerSource = "NONE",
            activityLabel = currentActivity.value,
            activityConfidence = activityConfidence.floatValue,
            critical = systemCritical.value,
            lightOn = lightOn.value
        )

        // ЛР6: додаємо сирі X, Y, Z у буфер моделі.
        sensorWindowBuffer.add(
            x = data.x,
            y = data.y,
            z = data.z
        )

        // ЛР6: запускаємо класифікацію,
        // коли накопичено достатньо даних.
        classifyIfReady(currentTime)
    }

    // ЛР7: виконуємо правило користувача.
    private fun processSmartRule(
        sensorX: Float
    ) {

        if (!smartRuleEnabled.value) {

            ruleHighSamples = 0
            smartRuleEngine.reset()
            return
        }

        val threshold =
            smartRuleThreshold.floatValue

        // Підтверджуємо перевищення порогу
        // двома послідовними вимірюваннями.
        if (sensorX > threshold) {

            ruleHighSamples =
                (ruleHighSamples + 1).coerceAtMost(2)

            if (ruleHighSamples < 2) {
                return
            }

        } else {

            ruleHighSamples = 0
        }

        if (
            smartRuleEngine.shouldTrigger(
                x = sensorX,
                enabled = smartRuleEnabled.value,
                threshold = threshold
            )
        ) {

            // Smart Scenario активує вібрацію.
            smartActuator.triggerAlarm()

            reportSystem(
                source = "SMART_RULE_VIBRATION",
                actionTriggered = true
            )
        }
    }

    // ЛР6: класифікація руху за допомогою моделі.
    private fun classifyIfReady(
        currentTime: Long
    ) {

        val classifier =
            activityClassifier ?: return

        // Перевіряємо, чи є достатня кількість вимірів,
        // чи завершився попередній inference
        // та чи минув потрібний інтервал.
        if (
            !sensorWindowBuffer.isReady() ||
            classificationJob?.isActive == true ||
            currentTime - lastClassificationTime <
            classificationInterval
        ) {

            return
        }

        lastClassificationTime = currentTime

        val sensorWindow =
            sensorWindowBuffer.getWindow()

        // ЛР6: inference виконуємо не в UI-потоці.
        classificationJob =
            lifecycleScope.launch {

                try {

                    val result =
                        withContext(Dispatchers.Default) {

                            synchronized(classifier) {
                                classifier.classify(sensorWindow)
                            }
                        }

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
                        result.label == "Jogging" &&
                                result.confidence >= 0.70f

                    sensorViewModel.setFastSaveMode(
                        joggingDetected
                    )

                    val now =
                        SystemClock.elapsedRealtime()

                    val recentMovement =
                        lastMotionTime?.let {

                            now - it <= 2500L

                        } ?: false

                    // ЛР6 + ЛР7:
                    // Низька впевненість моделі на тлі руху
                    // вважається аномальним станом.
                    //
                    // Для завершення аномалії використовуємо
                    // вищий поріг впевненості (55%),
                    // щоб уникати повторних спрацювань.
                    val confidenceThreshold =
                        if (anomalyActive) 0.55f else 0.45f

                    val anomalyDetected =
                        recentMovement &&
                                result.confidence < confidenceThreshold

                    val newAnomaly =
                        anomalyDetected && !anomalyActive

                    // Коли аномалія закінчилась,
                    // дозволяємо спрацювання наступної.
                    anomalyActive = anomalyDetected

                    systemCritical.value =
                        now < criticalUntil || anomalyActive

                    // Нова аномалія перемикає ліхтарик:
                    // OFF -> ON або ON -> OFF.
                    if (
                        newAnomaly &&
                        canToggleAutomatically(now)
                    ) {

                        toggleAutomatically(
                            source = "AI_ANOMALY",
                            currentTime = now
                        )
                    }

                    // ЛР7: зберігаємо звіт тільки:
                    // 1. При першій класифікації.
                    // 2. При зміні критичного стану.
                    // 3. При зміні прогнозу ML, але не частіше
                    //    ніж раз на 10 секунд.
                    //
                    // Якщо стан незмінний, звіт не створюємо.
                    if (
                        lastReportedActivity == null ||

                        lastReportedCritical !=
                        systemCritical.value ||

                        (
                                lastReportedActivity !=
                                        currentActivity.value &&

                                        now - lastReportTime >=
                                        reportInterval
                                )
                    ) {

                        reportSystem(
                            source = "NONE",
                            actionTriggered = false
                        )
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    Log.e(
                        "AI_CLASSIFIER",
                        "Classification error",
                        e
                    )

                    currentActivity.value =
                        "Model error"

                    activityConfidence.floatValue = 0f

                    anomalyActive = false

                    systemCritical.value =
                        SystemClock.elapsedRealtime() < criticalUntil
                }
            }
    }

    // ЛР7: не дозволяємо сенсору та ML-моделі
    // двічі перемикати ліхтарик через одну подію.
    private fun canToggleAutomatically(
        currentTime: Long
    ): Boolean {

        return lastAutomaticToggleTime?.let {

            currentTime - it >= 1000L

        } ?: true
    }

    // Автоматичне керування актуаторами.
    private fun toggleAutomatically(
        source: String,
        currentTime: Long
    ) {

        lastAutomaticToggleTime = currentTime

        // Вібрація при кожному новому спрацюванні.
        smartActuator.triggerAlarm()

        // Перемикаємо стан ліхтарика.
        val newLightState =
            !lightOn.value

        setLightState(newLightState)

        // ЛР7: автоматично надсилаємо команду
        // до Mock-IoT пристрою через BLE.
        sendBleLightState()

        // ЛР5 + ЛР7: зберігаємо результат спрацювання.
        val eventSource =
            if (newLightState) {
                source + "_ON"
            } else {
                source + "_OFF"
            }

        reportSystem(
            source = eventSource,
            actionTriggered = newLightState
        )
    }

    // Встановлюємо стан фізичного
    // та віртуального ліхтарика.
    private fun setLightState(
        status: Boolean
    ) {

        lightOn.value = status

        smartActuator.toggleFlashlight(status)

        // Якщо команда BLE ще очікує відправлення,
        // оновлюємо її відповідно до актуального стану.
        if (pendingBleCommand != null) {

            pendingBleCommand =
                if (status) {
                    "LIGHT_ON"
                } else {
                    "LIGHT_OFF"
                }
        }
    }

    // ЛР7: надсилання поточного стану на BLE-мок.
    private fun sendBleLightState() {

        pendingBleCommand =
            if (lightOn.value) {
                "LIGHT_ON"
            } else {
                "LIGHT_OFF"
            }

        flushBleCommand()
    }

    private fun flushBleCommand() {

        // Надсилаємо лише за наявності з'єднання.
        if (
            bleConnector.connectionState.value !=
            BleConnectionState.CONNECTED
        ) {

            return
        }

        val command =
            pendingBleCommand ?: return

        pendingBleCommand = null

        bleConnector.sendData(command)
    }

    // ЛР7: формуємо єдиний звіт
    // про сенсор, результат ML і стан актуатора.
    private fun reportSystem(
        source: String,
        actionTriggered: Boolean
    ) {

        lastReportTime =
            SystemClock.elapsedRealtime()

        lastReportedActivity =
            currentActivity.value

        lastReportedCritical =
            systemCritical.value

        // Звіт зберігається в Room та черзі Firebase.
        // CloudSyncViewModel автоматично синхронізує чергу.
        sensorViewModel.saveReport(

            payload = SensorPayload(

                timestamp =
                    System.currentTimeMillis(),

                value =
                    if (source == "NONE") {
                        rawSensorIntensity
                    } else {
                        currentSensorIntensity
                    },

                x = x.floatValue,
                y = y.floatValue,
                z = z.floatValue,

                activityLabel =
                    currentActivity.value,

                activityConfidence =
                    activityConfidence.floatValue,

                critical =
                    systemCritical.value,

                lightOn =
                    lightOn.value,

                triggerSource =
                    source
            ),

            actionTriggered =
                actionTriggered
        )
    }

    // ЛР7: збереження налаштувань сценарію
    // навіть після закриття застосунку.
    private fun saveRuleSettings() {

        rulePreferences.edit()
            .putBoolean(
                "enabled",
                smartRuleEnabled.value
            )
            .putFloat(
                "threshold",
                smartRuleThreshold.floatValue
            )
            .apply()
    }

    override fun onResume() {

        super.onResume()

        // Очищаємо попередні вимірювання.
        noiseFilter.reset()

        smartRuleEngine.reset()

        ruleHighSamples = 0

        sensorWindowBuffer.clear()

        lastMotionTime = null

        decisionEngine =
            DecisionEngine(
                AccelerometerSensor.SHAKE_THRESHOLD
            )

        // Починаємо зчитування даних,
        // коли застосунок активний.
        accelerometerSensor.startListening()

        // ЛР4: починаємо слухати Firebase.
        firebaseControlListener.startListening()
    }

    override fun onPause() {

        // Припиняємо зчитування,
        // коли застосунок переходить у фон.
        accelerometerSensor.stopListening()

        // ЛР6: припиняємо класифікацію.
        classificationJob?.cancel()

        sensorWindowBuffer.clear()

        anomalyActive = false

        criticalUntil = 0L

        systemCritical.value = false

        // ЛР4: припиняємо слухати Firebase.
        firebaseControlListener.stopListening()

        super.onPause()
    }

    override fun onDestroy() {

        // Звільняємо ресурси BLE.
        bleConnector.close()

        classificationJob?.cancel()

        // ЛР6: звільняємо TensorFlow Lite Interpreter.
        activityClassifier?.let { classifier ->

            synchronized(classifier) {
                classifier.close()
            }
        }

        super.onDestroy()
    }
}