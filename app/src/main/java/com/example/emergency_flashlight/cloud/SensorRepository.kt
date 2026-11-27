package com.example.emergency_flashlight.cloud

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

//роботу з мережею і Firebase
class SensorRepository(
    private val context: Context
) {
    // Перевіряємо, чи має пристрій доступ до інтернету.
    fun hasInternet(): Boolean {

        // Отримуємо системний сервіс, який відповідає за стан мережі.
        val connectivityManager =
            context.getSystemService(
                Context.CONNECTIVITY_SERVICE
            ) as ConnectivityManager

        // Отримуємо активне мережеве з'єднання.
        val network =
            connectivityManager.activeNetwork
                ?: return false

        // Отримуємо характеристики активної мережі.
        val capabilities =
            connectivityManager.getNetworkCapabilities(network)
                ?: return false

        // Перевіряємо, чи мережа має можливість доступу до інтернету.
        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        )
    }


    // Відправляємо об'єкт SensorPayload у Firebase Realtime Database.
    suspend fun sendSensorData(
        payload: SensorPayload
    ): Boolean {

        return try {
            val database =
                FirebaseProvider.database

            database
                .child("sensorData")
                .push() // Створюємо новий запис з унікальним ключем,
                .setValue(payload)// Записуємо в Firebase весь об'єкт SensorPayload.
                .await()

            Log.d(
                "CLOUD_SYNC",
                "Firebase saved: $payload"
            )

            true

        } catch (e: Exception) {

            Log.e(
                "CLOUD_SYNC",
                "Firebase error: ${e.message}"
            )

            false
        }
    }
}