package com.example.gestureshortcutsapp.helpers

import com.example.gestureshortcutsapp.monitor.GestureType
import kotlin.math.abs

data class ActuatorCommand(
    val activateFlashlight: Boolean = false,
    val triggerAlarmVibration: Boolean = false,
    val triggerShortHaptic: Boolean = false,
    val triggerCustomRuleAction: Boolean = false,
    val reason: String = "Без дій"
)

class DecisionEngine {

    // Алгоритм прийняття рішень (базові пороги + користувацький Smart-сценарій)
    fun evaluate(
        gesture: GestureType,
        xValue: Float,
        magnitude: Float,
        shakeThreshold: Float,
        isAutoControlEnabled: Boolean,
        isCustomRuleEnabled: Boolean,
        customXThreshold: Float
    ): ActuatorCommand {
        // 1. Перевірка користувацького Smart-сценарію: "Якщо |X| > поріг, увімкнути вібрацію"
        if (isCustomRuleEnabled && abs(xValue) > customXThreshold) {
            return ActuatorCommand(
                triggerCustomRuleAction = true,
                reason = "Smart-сценарій: |X| (${"%.1f".format(abs(xValue))}) > ${"%.1f".format(customXThreshold)}"
            )
        }

        if (!isAutoControlEnabled) {
            return ActuatorCommand(reason = "Автоматичний режим вимкнено")
        }

        return when {
            gesture == GestureType.SHAKE || magnitude > shakeThreshold -> {
                ActuatorCommand(
                    activateFlashlight = true,
                    triggerAlarmVibration = true,
                    reason = "Перевищено поріг прискорення (${"%.1f".format(magnitude)} > $shakeThreshold)"
                )
            }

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