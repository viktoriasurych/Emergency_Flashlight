package com.example.emergency_flashlight.ble

// дозволяє зробити асинхронну затримку, не блокуючи роботу всього застосунку.
import kotlinx.coroutines.delay

// Клас імітує роботу справжнього BLE-сканера.
class MockBleScanner {
    // suspend означає, що функція може виконувати асинхронні операції
    suspend fun scan(): List<BleDevice> {

        // Імітація часу реального BLE-сканування.
        delay(2000)


        return listOf(
            BleDevice(
                name = "Emergency Flashlight Hub",
                address = "02:00:00:00:00:01"
            )
        )
    }
}