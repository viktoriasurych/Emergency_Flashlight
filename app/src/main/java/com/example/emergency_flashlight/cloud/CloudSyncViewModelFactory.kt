package com.example.emergency_flashlight.cloud

import android.app.Application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider


// ЛР7:
// Factory для CloudSyncViewModel.
//
// Потрібна для Manual DI,
// щоб CloudSyncViewModel отримував
// готовий SensorRepository з AppContainer,
// а не створював його сам.
class CloudSyncViewModelFactory(

    private val application:
    Application,

    private val repository:
    SensorRepository

) : ViewModelProvider.Factory {


    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (
            modelClass.isAssignableFrom(
                CloudSyncViewModel::class.java
            )
        ) {

            @Suppress("UNCHECKED_CAST")
            return CloudSyncViewModel(
                application = application,
                repository = repository
            ) as T
        }


        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}