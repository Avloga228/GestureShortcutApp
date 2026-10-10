package com.example.gestureshortcutsapp.model

// Перелік базових жестів системи App Gesture Shortcuts
enum class GestureType(val title: String, val shortcutAction: String) {
    IDLE("Спокій (Idle)", "Очікування жесту..."),
    LEFT_TILT("Нахил вліво (Left Tilt)", "Шорткат: Камера"),
    RIGHT_TILT("Нахил вправо (Right Tilt)", "Шорткат: Налаштування"),
    FORWARD_TILT("Нахил вперед (Forward Tilt)", "Шорткат: Браузер"),
    SHAKE("Різке струшування (Shake)", "Актуатор: Ліхтарик (Torch)")
}

// Єдина модель стану сенсора
data class GestureSensorState(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val magnitude: Float = 9.81f,
    val tiltThreshold: Float = 6.5f,
    val shakeThreshold: Float = 12.5f,
    val currentGesture: GestureType = GestureType.IDLE,
    val timestamp: Long = System.currentTimeMillis()
)