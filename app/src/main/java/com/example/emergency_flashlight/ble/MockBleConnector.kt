package com.example.emergency_flashlight.ble

import android.util.Log
// CoroutineScope — область, у якій запускаються асинхронні операції.
import kotlinx.coroutines.CoroutineScope

// Dispatchers.Main означає, що робота зі станами UI виконується в головному потоці Android.
import kotlinx.coroutines.Dispatchers

// Job зберігає окрему асинхронну задачу, щоб її можна було скасувати.
import kotlinx.coroutines.Job

// SupervisorJob дозволяє незалежно керувати корутинами: скасування однієї задачі не повинно автоматично зупиняти всі інші.
import kotlinx.coroutines.SupervisorJob

// cancel() використовується для завершення CoroutineScope або Job.
import kotlinx.coroutines.cancel

// delay() створює асинхронну затримку, не блокуючи весь застосунок.
import kotlinx.coroutines.delay

// MutableStateFlow — змінюваний потік стану. Його значення можна оновлювати всередині класу.
import kotlinx.coroutines.flow.MutableStateFlow

// StateFlow — потік стану тільки для читання. UI може спостерігати за змінами.
import kotlinx.coroutines.flow.StateFlow

// Перетворює MutableStateFlow у StateFlow, щоб зовнішній код не міг напряму змінювати значення.
import kotlinx.coroutines.flow.asStateFlow

// launch запускає нову корутину.
import kotlinx.coroutines.launch

// Клас імітує роботу BLE-з'єднання.
class MockBleConnector(private val scanner: MockBleScanner = MockBleScanner()) : IBleConnector {

    // CoroutineScope використовується для запуску асинхронних BLE-операцій.
    // SupervisorJob — керує задачами окремо.
    // Dispatchers.Main — дозволяє безпечно оновлювати стан для UI.
    private val scope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main)


    // Поточний стан BLE-з'єднання.
    private val _connectionState =
        MutableStateFlow(BleConnectionState.DISCONNECTED)

    // Публічна версія стану тільки для читання. UI спостерігає за нею і оновлюється, коли змінюється стан BLE.
    val connectionState: StateFlow<BleConnectionState> =
        _connectionState.asStateFlow()

    // Список BLE-пристроїв, які були знайдені під час сканування.
    private val _devices =
        MutableStateFlow<List<BleDevice>>(
            emptyList()
        )

    // UI може читати список знайдених пристроїв, але не змінювати його напряму.
    val devices: StateFlow<List<BleDevice>> =
        _devices.asStateFlow()


    // Список повідомлень для Terminal у застосунку.
    private val _logs =
        MutableStateFlow<List<String>>(
            emptyList()
        )

    // UI читає повідомлення з цього StateFlow і показує їх у Terminal.
    val logs: StateFlow<List<String>> =
        _logs.asStateFlow()


    // Тут зберігається пристрій, до якого зараз встановлено з'єднання.
    private var connectedDevice: BleDevice? = null


    // Зберігає асинхронну задачу підключення. Потрібно, щоб її можна було скасувати, наприклад під час disconnect().
    private var connectJob: Job? = null

    // Зберігає асинхронну задачу передачі даних. Її також можна скасувати.
    private var transferJob: Job? = null

    // Запускає пошук BLE-пристроїв.
    fun startScan() {

        // Сканування дозволяється тільки тоді, коли зараз немає активного підключення.
        if (
            _connectionState.value !=
            BleConnectionState.DISCONNECTED
        ) {
            return
        }

        // Запускається окрема корутина, тому сканування не блокує інтерфейс.
        scope.launch {

            _connectionState.value =
                BleConnectionState.SCANNING

            addLog(
                "Scanning for BLE devices..."
            )

            val foundDevices =
                scanner.scan()

            // Отриманий список пристроїв
            _devices.value =
                foundDevices

            _connectionState.value =
                BleConnectionState.DISCONNECTED

            // Перевіряється, чи було знайдено пристрій.
            if (foundDevices.isNotEmpty()) {
                addLog(
                    "Found: ${foundDevices.first().name}"
                )

            } else {

                addLog(
                    "No BLE devices found"
                )
            }
        }
    }



    // Виконує підключення до знайденого пристрою.
    override fun connect() {

        val device =
            _devices.value.firstOrNull()

        if (device == null) {

            addLog(
                "Connect failed: no device found"
            )

            return
        }

        // Якщо вже є підключення, повторно connect() не виконується.
        if (
            _connectionState.value ==
            BleConnectionState.CONNECTED
        ) {
            return
        }

        // Якщо попередня спроба підключення ще не завершилась, вона скасовується.
        connectJob?.cancel()

        // Створюється нова асинхронна задача підключення.
        connectJob =
            scope.launch {

                _connectionState.value =
                    BleConnectionState.CONNECTING

                addLog(
                    "Connecting to ${device.name}..."
                )

                delay(700)

                // Знайдений пристрій запам'ятовується як поточний підключений пристрій.
                connectedDevice =
                    device

                _connectionState.value =
                    BleConnectionState.CONNECTED

                addLog(
                    "Connected to ${device.name}"
                )
            }
    }



    // Розриває BLE-з'єднання.
    override fun disconnect() {

        // Якщо підключення ще виконується, воно скасовується.
        connectJob?.cancel()

        // Якщо виконується передача даних, вона також скасовується.
        transferJob?.cancel()

        val deviceName =
            connectedDevice?.name

        // Поточного підключеного пристрою більше немає.
        connectedDevice =
            null

        _connectionState.value =
            BleConnectionState.DISCONNECTED

        if (deviceName != null) {

            addLog(
                "Disconnected from $deviceName"
            )

        } else {

            addLog(
                "Disconnected"
            )
        }
    }



    // Реалізація sendData()
    override fun sendData(
        data: String
    ) {

        // Передавати дані можна тільки коли пристрій підключений.
        if (
            _connectionState.value !=
            BleConnectionState.CONNECTED
        ) {

            addLog(
                "Send failed: device is not connected"
            )
            return
        }

        // Якщо попередня передача ще виконується, вона скасовується.
        transferJob?.cancel()


        transferJob =
            scope.launch {

                // На час передачі даних стан стає TRANSFERRING.
                _connectionState.value =
                    BleConnectionState.TRANSFERRING


                // операції WRITE.
                addLog(
                    "WRITE -> COMMAND " +
                            "[${BleProfile.COMMAND_CHARACTERISTIC_UUID.take(8)}]: " +
                            data
                )


                delay(300)


                // Формується статус, який віртуальний пристрій повертає у відповідь.
                val status =
                    when (data) {

                        "LIGHT_ON" ->
                            "ON"

                        "LIGHT_OFF" ->
                            "OFF"

                        else ->
                            data
                    }


                // Імітація операції NOTIFY.
                addLog(
                    "NOTIFY <- STATUS " +
                            "[${BleProfile.STATUS_CHARACTERISTIC_UUID.take(8)}]: " +
                            status
                )

                _connectionState.value =
                    BleConnectionState.CONNECTED
            }
    }


    private fun addLog(
        message: String
    ) {

        Log.d(
            LOG_TAG,
            message
        )


        _logs.value =
            (_logs.value + message)
                .takeLast(20)
    }



    fun close() {

        connectJob?.cancel()

        transferJob?.cancel()

        scope.cancel()
    }

    companion object {

        const val LOG_TAG =
            "BLE_MOCK"
    }
}