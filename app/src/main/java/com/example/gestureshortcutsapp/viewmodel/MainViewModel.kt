package com.example.gestureshortcutsapp.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt
import com.example.gestureshortcutsapp.model.*
import kotlin.math.abs

class MainViewModel : ViewModel() {

    private val _sensorState = MutableStateFlow(GestureSensorState())
    val sensorState: StateFlow<GestureSensorState> = _sensorState.asStateFlow()

    // Час останнього спрацювання тряски (щоб утримувати стан SHAKE і не пускати хибні нахили)
    private var lastShakeTimestamp: Long = 0L
    private val shakeHoldDurationMs: Long = 800L // Утримуємо стан Shake 0.8 секунди

    // Максимально допустиме значення на "непотрібній" осі під час чистого нахилу
    private val maxCrossAxisNoise = 3.5f

    fun updateSensorData(ax: Float, ay: Float, az: Float) {
        val currentState = _sensorState.value
        val now = System.currentTimeMillis()

        val tiltLimit = currentState.tiltThreshold
        val shakeLimit = currentState.shakeThreshold

        // 1. Обчислюємо модуль сумарного вектора прискорення |a|
        val totalMagnitude = sqrt(ax * ax + ay * ay + az * az)

        // 2. Перевіряємо, чи пристрій перебуває у стані спокійної гравітації (немає різкого руху/тряски)
        // У спокої |a| завжди близько 9.81 м/с^2. Якщо телефон смикають, |a| виходить за межі [8.5 .. 11.2]
        val isStableGravity = totalMagnitude in 8.5f..11.2f

        // 3. Перевіряємо ізоляцію осей (щоб працювала тільки потрібна комбінація координат)
        // Нахил вліво: X > 6.5, телефон не завалений по Y, гравітація стабільна
        val isCleanLeftTilt = (ax > tiltLimit) && (abs(ay) < maxCrossAxisNoise) && isStableGravity

        // Нахил вправо: X < -6.5, телефон не завалений по Y, гравітація стабільна
        val isCleanRightTilt = (ax < -tiltLimit) && (abs(ay) < maxCrossAxisNoise) && isStableGravity

        // Нахил вперед (від себе, екраном догори):
        // Координата Y опустилася нижче порогу (ay < 3.5), X рівний (|ax| < 3.5),
        // А головне: Z > 6.5 (це гарантує, що телефон лежить саме екраном догори, а не вниз)
        val isCleanForwardTilt = (ay < maxCrossAxisNoise) &&
                (az > tiltLimit) &&
                (abs(ax) < maxCrossAxisNoise) &&
                isStableGravity
        // 4. Визначаємо жест із пріоритетом тряски та захистом від перехресних спрацювань
        val detectedGesture = when {
            // Якщо зараз перевищено поріг тряски (12.5 м/с^2) -> фіксуємо SHAKE і запам'ятовуємо час
            totalMagnitude > shakeLimit -> {
                lastShakeTimestamp = now
                GestureType.SHAKE
            }
            // Якщо тряска щойно була (менше ніж 0.8 сек тому) -> тримаємо SHAKE, ігноруючи випадкові нахили
            (now - lastShakeTimestamp) < shakeHoldDurationMs -> {
                GestureType.SHAKE
            }
            // Чисті ізольовані нахили (спрацьовують тільки без тряски і без діагонального перекосу)
            isCleanLeftTilt -> GestureType.LEFT_TILT
            isCleanRightTilt -> GestureType.RIGHT_TILT
            isCleanForwardTilt -> GestureType.FORWARD_TILT
            else -> GestureType.IDLE
        }

        _sensorState.value = currentState.copy(
            x = ax,
            y = ay,
            z = az,
            magnitude = totalMagnitude,
            currentGesture = detectedGesture,
            timestamp = now
        )
    }
}