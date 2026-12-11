package com.example.emergency_flashlight.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

import com.example.emergency_flashlight.data.local.SensorRecordRepository


// ЛР7:
// Factory потрібна, тому що SensorViewModel
// тепер має параметр SensorRecordRepository.
//
// Звичайний ViewModelProvider вже не може
// просто створити SensorViewModel сам,
// тому передаємо залежність через Factory.
class SensorViewModelFactory(
    private val repository:
    SensorRecordRepository
) : ViewModelProvider.Factory {


    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (
            modelClass.isAssignableFrom(
                SensorViewModel::class.java
            )
        ) {

            @Suppress("UNCHECKED_CAST")
            return SensorViewModel(
                repository
            ) as T
        }


        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}