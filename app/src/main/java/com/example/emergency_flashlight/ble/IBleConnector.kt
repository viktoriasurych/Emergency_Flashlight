package com.example.emergency_flashlight.ble

// Інтерфейс описує, які основні дії має підтримувати BLE-з'єднання.
interface IBleConnector {

    // Метод для підключення до BLE-пристрою.
    fun connect()

    // Метод для розірвання з'єднання з BLE-пристроєм.
    fun disconnect()

    // Метод для передавання даних на BLE-пристрій.
    fun sendData(data: String)
}