package com.example.gestureshortcutsapp.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Клас обробки апаратних та віртуальних сенсорів.
 * Інкапсулює роботу з SensorManager та гарантує коректне керування ресурсами.
 */
class AccelerometerManager(
    context: Context,
    private val onSensorDataChanged: (x: Float, y: Float, z: Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    // Реєстрація слухача (викликається в onResume)
    fun startListening() {
        accelerometer?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_UI
            )
        }
    }

    // Відключення слухача для енергозбереження (обов'язково викликається в onPause)
    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            onSensorDataChanged(
                event.values[0], // Вісь X
                event.values[1], // Вісь Y
                event.values[2]  // Вісь Z
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Зміна точності сенсора не використовується в межах поточної задачі
    }
}