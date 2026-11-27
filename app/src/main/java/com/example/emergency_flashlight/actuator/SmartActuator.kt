package com.example.emergency_flashlight.actuator

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.VibrationEffect
import android.os.VibratorManager
import android.util.Log

class SmartActuator(
    private val context: Context
) {

    fun triggerAlarm() {

        val vibratorManager =
            context.getSystemService(
                Context.VIBRATOR_MANAGER_SERVICE
            ) as VibratorManager

        val vibrator =
            vibratorManager.defaultVibrator

        Log.d(
            "SMART_ACTUATOR",
            "Vibration triggered. hasVibrator=${vibrator.hasVibrator()}"
        )

        vibrator.vibrate(
            VibrationEffect.createOneShot(
                500,
                VibrationEffect.DEFAULT_AMPLITUDE
            )
        )
    }


    // ліхтарик
    fun toggleFlashlight(status: Boolean) {

        // Спочатку перевіряємо, чи пристрій взагалі має спалах.
        val hasFlash =
            context.packageManager.hasSystemFeature(
                PackageManager.FEATURE_CAMERA_FLASH
            )

        if (!hasFlash) {

            Log.d(
                "SMART_ACTUATOR",
                "Camera flash is not available"
            )

            return
        }

        val cameraManager =
            context.getSystemService(
                Context.CAMERA_SERVICE
            ) as CameraManager

        try {

            // Шукаємо камеру, яка підтримує flash.
            val cameraId =
                cameraManager.cameraIdList.firstOrNull { id ->

                    val characteristics =
                        cameraManager.getCameraCharacteristics(id)

                    characteristics.get(
                        CameraCharacteristics.FLASH_INFO_AVAILABLE
                    ) == true
                }

            // Якщо відповідної камери немає — завершуємо функцію.
            if (cameraId == null) {
                return
            }

            // вмикаємо або вимикаємо torch.
            cameraManager.setTorchMode(
                cameraId,
                status
            )

        } catch (e: Exception) {

            Log.e(
                "SMART_ACTUATOR",
                "Flashlight error: ${e.message}"
            )
        }
    }
}