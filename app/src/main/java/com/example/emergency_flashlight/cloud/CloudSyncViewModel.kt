package com.example.emergency_flashlight.cloud

import android.app.Application
import android.util.Log

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch


// Керування логікою хмарної синхронізації.
class CloudSyncViewModel(
    application: Application,
    private val repository: SensorRepository
) : AndroidViewModel(application) {

    // Поточний стан синхронізації.
    private val _syncState =
        MutableStateFlow(CloudSyncState.IDLE)

    val syncState: StateFlow<CloudSyncState> =
        _syncState.asStateFlow()


    // ЛР7: інтервали перевірки та повторних спроб.
    companion object {

        // Звичайна перевірка — раз на 2 секунди.
        private const val NORMAL_INTERVAL = 2000L

        // Початкова затримка після помилки.
        private const val INITIAL_RETRY_INTERVAL = 5000L

        // Максимальна затримка після повторних помилок.
        private const val MAX_RETRY_INTERVAL = 60000L
    }


    private var retryInterval = INITIAL_RETRY_INTERVAL


    // ЛР7: кількість невідправлених записів.
    val pendingCount: StateFlow<Int> =
        repository.pendingCount
            .catch { e ->

                Log.e(
                    "CLOUD_SYNC",
                    "Cannot read pending count",
                    e
                )

                _syncState.value =
                    CloudSyncState.ERROR

                emit(0)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = 0
            )


    init {

        // ЛР7: автоматична синхронізація накопичених даних.
        // Корутина працює протягом життя ViewModel.
        viewModelScope.launch {

            while (isActive) {

                var nextDelay = NORMAL_INTERVAL

                try {

                    val count =
                        repository.getPendingCount()


                    if (!repository.hasInternet()) {

                        // Інтернету немає.
                        // Записи залишаються в Room.
                        // Запити до Firebase не надсилаються.
                        _syncState.value =
                            CloudSyncState.PENDING

                        retryInterval =
                            INITIAL_RETRY_INTERVAL


                    } else if (count > 0) {

                        // Є інтернет і невідправлені записи.
                        _syncState.value =
                            CloudSyncState.SYNCING

                        val success =
                            repository.syncPendingRecords()


                        if (!repository.hasInternet()) {

                            _syncState.value =
                                CloudSyncState.PENDING

                            retryInterval =
                                INITIAL_RETRY_INTERVAL


                        } else if (success) {

                            // Синхронізація пройшла успішно.
                            retryInterval =
                                INITIAL_RETRY_INTERVAL

                            _syncState.value =
                                if (repository.getPendingCount() == 0) {

                                    CloudSyncState.SUCCESS

                                } else {

                                    CloudSyncState.SYNCING
                                }


                        } else {

                            // ЛР7: Firebase повернув помилку.
                            _syncState.value =
                                CloudSyncState.ERROR

                            // Поступово збільшуємо затримку:
                            // 5, 10, 20, 40, 60 секунд.
                            nextDelay = retryInterval

                            retryInterval =
                                (retryInterval * 2)
                                    .coerceAtMost(MAX_RETRY_INTERVAL)
                        }


                    } else {

                        // Черга порожня.
                        // Нічого у Firebase не надсилаємо.
                        _syncState.value =
                            CloudSyncState.SUCCESS

                        retryInterval =
                            INITIAL_RETRY_INTERVAL
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    Log.e(
                        "CLOUD_SYNC",
                        "Sync failed",
                        e
                    )

                    _syncState.value =
                        CloudSyncState.ERROR

                    nextDelay = retryInterval

                    retryInterval =
                        (retryInterval * 2)
                            .coerceAtMost(MAX_RETRY_INTERVAL)
                }


                // Очікуємо перед наступною перевіркою.
                delay(nextDelay)
            }
        }
    }


    // ЛР3: метод надсилання сенсорних даних.
    fun sendSensorData(
        x: Float,
        y: Float,
        z: Float,
        intensity: Float
    ) {

        viewModelScope.launch {

            try {

                repository.enqueue(
                    SensorPayload(
                        timestamp = System.currentTimeMillis(),
                        value = intensity,
                        x = x,
                        y = y,
                        z = z
                    )
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                Log.e(
                    "CLOUD_SYNC",
                    "Cannot enqueue data",
                    e
                )

                _syncState.value =
                    CloudSyncState.ERROR
            }
        }
    }
}