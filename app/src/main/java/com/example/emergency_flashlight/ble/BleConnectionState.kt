package com.example.emergency_flashlight.ble

// Перелік усіх можливих станів BLE-з'єднання
enum class BleConnectionState(

    // для відображення в інтерфейсі.
    val label: String
) {
    DISCONNECTED("Disconnected"),
    SCANNING("Scanning"),

    CONNECTING("Connecting"),

    CONNECTED("Connected"),

    // Виконується передавання даних.
    // Після завершення WRITE/NOTIFY стан знову стає CONNECTED.
    TRANSFERRING("Transferring")
}