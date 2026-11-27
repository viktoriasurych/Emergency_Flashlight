package com.example.emergency_flashlight.cloud

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

//керування логікою синхронізації
class CloudSyncViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository =
        SensorRepository(application)


    // Зберігає поточний стан синхронізації
    private val _syncState =
        MutableStateFlow(
            CloudSyncState.IDLE
        )

    val syncState: StateFlow<CloudSyncState> =
        _syncState.asStateFlow()


    fun sendSensorData(
        x: Float,
        y: Float,
        z: Float,
        intensity: Float
    ) {

        val data =
            SensorPayload(
                deviceId = "emergency-flashlight-01",
                timestamp = System.currentTimeMillis(),
                value = intensity,
                type = "accelerometer",
                x = x,
                y = y,
                z = z
            )

        viewModelScope.launch {
            if (!repository.hasInternet()) {
                // Якщо інтернету немає
                _syncState.value =
                    CloudSyncState.PENDING

                return@launch
            }

            // Інтернет є
            _syncState.value =
                CloudSyncState.SYNCING


            // відправляє data у Firebase
            val success =
                repository.sendSensorData(
                    data
                )


            _syncState.value =
                if (success) {
                    CloudSyncState.SUCCESS
                } else {
                    CloudSyncState.ERROR
                }
        }
    }
}