package com.example.emergency_flashlight.viewmodel

import android.util.Log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.emergency_flashlight.cloud.SensorPayload
import com.example.emergency_flashlight.data.local.SensorRecord
import com.example.emergency_flashlight.data.local.SensorRecordRepository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import kotlin.math.abs


// Керування логікою даних для екрана.
class SensorViewModel(
    private val repository: SensorRecordRepository
) : ViewModel() {

    // ЛР7: стан помилки локальної БД.
    private val _storageError =
        MutableStateFlow<String?>(null)

    val storageError =
        _storageError.asStateFlow()


    // Останні 50 записів із БД.
    // StateFlow дозволяє UI автоматично реагувати на зміни.
    val records: StateFlow<List<SensorRecord>> =
        repository.last50Records
            .catch { e ->

                Log.e(
                    "ROOM_STORAGE",
                    "Cannot read history",
                    e
                )

                _storageError.value =
                    "Cannot read local history"

                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(
                    stopTimeoutMillis = 5000
                ),
                initialValue = emptyList()
            )


    // Остання інтенсивність, яка була збережена.
    private var lastSavedIntensity: Float? = null

    // Час останнього запису сенсорних даних.
    private var lastSavedTime = 0L

    // Після очищення БД короткий час
    // не записуємо нові сенсорні значення.
    private var savingPausedUntil = 0L


    // ЛР6: звичайний інтервал 250 мс,
    // під час Jogging — 100 мс.
    private var currentSaveInterval =
        NORMAL_SAVE_INTERVAL


    companion object {

        // Мінімальна зміна інтенсивності.
        private const val SAVE_DELTA = 1f

        private const val NORMAL_SAVE_INTERVAL = 250L

        private const val JOGGING_SAVE_INTERVAL = 100L

        private const val CLEAR_PAUSE = 1000L
    }


    // ЛР6: перемикаємо частоту запису в Room.
    fun setFastSaveMode(enabled: Boolean) {

        currentSaveInterval =
            if (enabled) {
                JOGGING_SAVE_INTERVAL
            } else {
                NORMAL_SAVE_INTERVAL
            }
    }


    // Зберігає одне вимірювання сенсора.
    fun saveSensorReading(
        sensorValue: Float,
        actionTriggered: Boolean,
        triggerSource: String,
        activityLabel: String = "Waiting",
        activityConfidence: Float = 0f,
        critical: Boolean = false,
        lightOn: Boolean = false
    ) {

        val currentTime =
            System.currentTimeMillis()

        val actuatorEvent =
            triggerSource != "NONE"


        // Після очищення історії тимчасово
        // не записуємо звичайні сенсорні значення.
        if (
            !actuatorEvent &&
            currentTime < savingPausedUntil
        ) {
            return
        }


        val previousValue =
            lastSavedIntensity


        // Перевіряємо, чи зміна сенсора достатньо велика.
        val significantChange =
            previousValue == null ||
                    abs(sensorValue - previousValue) >= SAVE_DELTA


        // Перевіряємо мінімальний інтервал.
        val enoughTimePassed =
            currentTime - lastSavedTime >= currentSaveInterval


        // Події актуатора записуємо незалежно
        // від зміни інтенсивності.
        val shouldSave =
            actuatorEvent ||
                    (significantChange && enoughTimePassed)


        if (!shouldSave) {
            return
        }


        lastSavedIntensity = sensorValue

        lastSavedTime = currentTime


        writeSafely {

            repository.insertRecord(
                sensorValue = sensorValue,
                actionTriggered = actionTriggered,
                triggerSource = triggerSource,
                activityLabel = activityLabel,
                activityConfidence = activityConfidence,
                critical = critical,
                lightOn = lightOn,
                timestamp = currentTime
            )
        }
    }


    // Зберігає ручну або дистанційну
    // зміну стану актуатора.
    fun saveActuatorEvent(
        sensorValue: Float,
        actionTriggered: Boolean,
        triggerSource: String
    ) {

        writeSafely {

            repository.insertRecord(
                sensorValue = sensorValue,
                actionTriggered = actionTriggered,
                triggerSource = triggerSource
            )
        }
    }


    // ЛР7: зберігаємо повний звіт про стан системи
    // в Room та черзі синхронізації Firebase.
    fun saveReport(
        payload: SensorPayload,
        actionTriggered: Boolean = false
    ) {

        writeSafely {

            repository.saveReport(
                payload,
                actionTriggered
            )
        }
    }


    // Повністю очищає локальну історію.
    fun clearHistory() {

        savingPausedUntil =
            System.currentTimeMillis() + CLEAR_PAUSE

        writeSafely {

            repository.clearHistory()

            lastSavedTime =
                System.currentTimeMillis()
        }
    }


    // ЛР7: безпечне виконання операцій із БД.
    // Наприклад, якщо на пристрої закінчиться пам'ять,
    // застосунок повідомить про помилку.
    private fun writeSafely(
        block: suspend () -> Unit
    ) {

        viewModelScope.launch {

            try {

                block()

                _storageError.value = null

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                Log.e(
                    "ROOM_STORAGE",
                    "Local database write failed",
                    e
                )

                _storageError.value =
                    "Local storage error. Check free space."
            }
        }
    }
}