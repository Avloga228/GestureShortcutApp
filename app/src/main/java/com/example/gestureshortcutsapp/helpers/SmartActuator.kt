package com.example.gestureshortcutsapp.helpers

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

class SmartActuator(private val context: Context) {

    private val tag = "SMART_ACTUATOR"

    // Перевірка апаратної наявності спалаху за вимогами методички
    private val hasFlashFeature: Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    private val cameraManager: CameraManager? =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    // Знаходимо ID камери, яка має спалах (зазвичай задня камера "0")
    private val flashCameraId: String? by lazy {
        try {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            Log.e(tag, "Помилка пошуку камери зі спалахом: ${e.message}")
            null
        }
    }

    // Отримання сервісу вібрації з урахуванням версії Android (API 31+)
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    // Увімкнення або вимкнення ліхтарика (прожектора)
    fun toggleFlashlight(status: Boolean): Boolean {
        if (!hasFlashFeature || flashCameraId == null) {
            Log.w(tag, "Апаратний спалах недоступний. Віртуальний стан ліхтарика: $status")
            return status
        }

        return try {
            cameraManager?.setTorchMode(flashCameraId!!, status)
            Log.d(tag, "Ліхтарик перемкнено у стан: $status")
            status
        } catch (e: Exception) {
            Log.e(tag, "Не вдалося змінити стан ліхтарика: ${e.message}")
            false
        }
    }

    // Довгий тривожний вібросигнал (сирена/тривога при сильному струшуванні)
    fun triggerAlarm() {
        Log.d(tag, "Активація тривожного вібровідгуку (500 мс)")
        vibrateForDuration(500L)
    }

    // Короткий тактильний відгук при розпізнаванні звичайного нахилу
    fun triggerHapticClick() {
        Log.d(tag, "Активація тактильного відгуку шорткату (80 мс)")
        vibrateForDuration(80L)
    }

    private fun vibrateForDuration(durationMs: Long) {
        try {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) {
                Log.w(tag, "Вібромотор відсутній на цьому пристрої")
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (e: Exception) {
            Log.e(tag, "Помилка вібрації: ${e.message}")
        }
    }
}