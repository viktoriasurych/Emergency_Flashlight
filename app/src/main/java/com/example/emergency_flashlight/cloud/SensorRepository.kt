package com.example.emergency_flashlight.cloud

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log

import com.example.emergency_flashlight.data.pending.PendingCloudRepository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull


// Робота з мережею і Firebase.
class SensorRepository(
    context: Context,
    private val pendingRepository: PendingCloudRepository
) {

    private val connectivityManager =
        context.applicationContext.getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

    // Захист від одночасної синхронізації.
    private val syncMutex = Mutex()

    val pendingCount = pendingRepository.pendingCount


    // Перевіряємо, чи має пристрій доступ до інтернету.
    fun hasInternet(): Boolean {

        val network =
            connectivityManager.activeNetwork
                ?: return false

        val capabilities =
            connectivityManager.getNetworkCapabilities(network)
                ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) && capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }


    // Спочатку зберігаємо дані локально.
    suspend fun enqueue(payload: SensorPayload) {
        pendingRepository.savePending(payload)
    }


    // Відправляємо об'єкт SensorPayload у Firebase.
    suspend fun sendSensorData(
        payload: SensorPayload
    ): Boolean {

        return try {

            val success = withTimeoutOrNull(8000L) {

                FirebaseProvider.database
                    .child("sensorData")

                    // Стабільний ключ захищає від дублювання.
                    .child(payload.syncKey)

                    .setValue(payload)
                    .await()

                true

            } ?: false

            if (success) {
                Log.d(
                    "CLOUD_SYNC",
                    "Firebase saved: $payload"
                )
            }

            success

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            Log.e(
                "CLOUD_SYNC",
                "Firebase error: ${e.message}",
                e
            )

            false
        }
    }


    // ЛР7: синхронізація накопичених записів.
    suspend fun syncPendingRecords(): Boolean =
        syncMutex.withLock {

            if (!hasInternet()) {
                return@withLock false
            }

            val records =
                pendingRepository.getAllPending()

            for (record in records) {

                if (!hasInternet()) {
                    return@withLock false
                }

                val success =
                    sendSensorData(record.toPayload())

                if (!success) {
                    return@withLock false
                }

                // Видаляємо тільки успішно відправлений запис.
                pendingRepository.deletePending(record.id)
            }

            true
        }


    suspend fun getPendingCount(): Int =
        pendingRepository.getPendingCount()
}