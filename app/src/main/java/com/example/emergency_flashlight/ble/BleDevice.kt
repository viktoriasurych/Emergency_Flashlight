package com.example.emergency_flashlight.ble

// Модель одного BLE-пристрою
data class BleDevice(
    val name: String,
    val address: String
)