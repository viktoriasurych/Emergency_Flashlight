package com.example.emergency_flashlight.ble

object BleProfile {

    const val SERVICE_UUID =
        "8f0a0001-4d3b-4c2a-9f10-1234567890ab"

    // пристрій повідомляє застосунку свій стан.
    const val STATUS_CHARACTERISTIC_UUID =
        "8f0a0002-4d3b-4c2a-9f10-1234567890ab"

    // застосунок передає команду пристрою.
    const val COMMAND_CHARACTERISTIC_UUID =
        "8f0a0003-4d3b-4c2a-9f10-1234567890ab"
}