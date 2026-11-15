package com.example.gestureshortcutsapp.helpers

import com.example.gestureshortcutsapp.monitor.GestureType

// Результат роботи логічного блоку: які актуатори потрібно активувати
data class ActuatorCommand(
    val activateFlashlight: Boolean = false,
    val triggerAlarmVibration: Boolean = false,
    val triggerShortHaptic: Boolean = false,
    val reason: String = "Без дій"
)

class DecisionEngine {

    // Алгоритм прийняття рішень (IF sensor_value > threshold THEN activate_actuator)
    fun evaluate(
        gesture: GestureType,
        magnitude: Float,
        shakeThreshold: Float,
        isAutoControlEnabled: Boolean
    ): ActuatorCommand {
        // Якщо автоматичний режим вимкнено користувачем у Manual Control - блокуємо реакції
        if (!isAutoControlEnabled) {
            return ActuatorCommand(reason = "Автоматичний режим вимкнено")
        }

        return when {
            // Критичне перевищення порогу прискорення (струшування) -> прожектор + тривожна вібрація
            gesture == GestureType.SHAKE || magnitude > shakeThreshold -> {
                ActuatorCommand(
                    activateFlashlight = true,
                    triggerAlarmVibration = true,
                    reason = "Перевищено поріг прискорення (${"%.1f".format(magnitude)} > $shakeThreshold)"
                )
            }

            // Розпізнано нахил -> короткий тактильний відгук підтвердження команди
            gesture == GestureType.LEFT_TILT ||
                    gesture == GestureType.RIGHT_TILT ||
                    gesture == GestureType.FORWARD_TILT -> {
                ActuatorCommand(
                    triggerShortHaptic = true,
                    reason = "Активовано жест: ${gesture.title}"
                )
            }

            else -> ActuatorCommand()
        }
    }
}