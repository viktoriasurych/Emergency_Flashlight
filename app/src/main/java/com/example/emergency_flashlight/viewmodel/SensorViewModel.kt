package com.example.emergency_flashlight.viewmodel

import android.app.Application

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

import com.example.emergency_flashlight.data.local.SensorDatabase
import com.example.emergency_flashlight.data.local.SensorRecord
import com.example.emergency_flashlight.data.local.SensorRecordRepository

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import kotlin.math.abs


// керувати логікою даних для екрана
class SensorViewModel(
    application: Application
) : AndroidViewModel(application) {

    // Отримуємо єдиний екземпляр локальної Room БД.
    private val database =
        SensorDatabase.getDatabase(application)

    // Repository є посередником між ViewModel та Room.
    private val repository =
        SensorRecordRepository(
            database.sensorDao()
        )

    // Останні 50 записів із БД.
    // StateFlow дозволяє UI автоматично реагувати на зміни.
    val records: StateFlow<List<SensorRecord>> =
        repository.last50Records.stateIn(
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


    // ЛР6:
    // Поточний інтервал запису даних у Room.
    // У звичайному режимі 250 мс,
    // під час Jogging — 100 мс.
    private var currentSaveInterval =
        NORMAL_SAVE_INTERVAL


    companion object {

        // Мінімальна зміна intensity,
        // яку вважаємо суттєвою.
        private const val SAVE_DELTA = 1f

        // ЛР5: стандартний інтервал.
        private const val NORMAL_SAVE_INTERVAL = 250L

        // ЛР6: прискорений запис,
        // якщо модель визначила Jogging.
        private const val JOGGING_SAVE_INTERVAL = 100L

        private const val CLEAR_PAUSE = 1000L
    }


    // ЛР6:
    // Перемикає частоту запису в Room.
    fun setFastSaveMode(
        enabled: Boolean
    ) {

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
        triggerSource: String
    ) {

        val currentTime =
            System.currentTimeMillis()


        // Після очищення історії короткий час
        // не приймаємо нові сенсорні записи.
        if (
            currentTime <
            savingPausedUntil
        ) {
            return
        }


        val previousValue =
            lastSavedIntensity


        // Перевіряємо, чи зміна сенсора
        // достатньо велика.
        val significantChange =
            previousValue == null ||
                    abs(
                        sensorValue -
                                previousValue
                    ) >= SAVE_DELTA


        // ЛР5 + ЛР6:
        // Інтервал тепер може бути
        // 250 мс або 100 мс.
        val enoughTimePassed =
            currentTime -
                    lastSavedTime >=
                    currentSaveInterval


        val actuatorEvent =
            triggerSource != "NONE"


        // Зберігай запис, якщо:
        // або сталася подія актуатора,
        // або значення сенсора суттєво змінилось
        // І пройшло достатньо часу.
        val shouldSave =
            actuatorEvent ||
                    (
                            significantChange &&
                                    enoughTimePassed
                            )


        if (!shouldSave) {
            return
        }


        lastSavedIntensity =
            sensorValue

        lastSavedTime =
            currentTime


        viewModelScope.launch {

            repository.insertRecord(
                sensorValue = sensorValue,
                actionTriggered = actionTriggered,
                triggerSource = triggerSource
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

        viewModelScope.launch {

            repository.insertRecord(
                sensorValue = sensorValue,
                actionTriggered = actionTriggered,
                triggerSource = triggerSource
            )
        }
    }

    fun clearHistory() {

        // Ставимо коротку паузу,
        // щоб сенсор одразу не створив новий рядок.
        savingPausedUntil =
            System.currentTimeMillis() +
                    CLEAR_PAUSE


        viewModelScope.launch {

            repository.clearHistory()

            lastSavedTime =
                System.currentTimeMillis()
        }
    }
}