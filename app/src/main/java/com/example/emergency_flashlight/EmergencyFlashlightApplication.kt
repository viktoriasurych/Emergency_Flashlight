package com.example.emergency_flashlight

import android.app.Application

import com.example.emergency_flashlight.di.AppContainer


// ЛР7:
// Власний Application-клас застосунку.
//
// Він створюється один раз
// при запуску всього застосунку
// і живе, поки працює процес.
//
// Тут зберігаємо AppContainer,
// щоб усі частини програми могли
// отримувати спільні залежності.
class EmergencyFlashlightApplication :
    Application() {


    // Контейнер Manual DI.
    //
    // Створюється один раз
    // і містить Room, Repository
    // та інші спільні залежності.
    lateinit var container:
            AppContainer

        private set


    override fun onCreate() {
        super.onCreate()


        // Створюємо контейнер залежностей
        // один раз при запуску застосунку.
        container =
            AppContainer(
                applicationContext
            )
    }
}