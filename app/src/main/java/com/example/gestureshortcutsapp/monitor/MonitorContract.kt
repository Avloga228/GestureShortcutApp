package com.example.gestureshortcutsapp.monitor

import com.example.gestureshortcutsapp.repository.SensorRecord

enum class GestureType(val title: String, val command: String) {
    IDLE("Очікування руху...", "NONE"),
    LEFT_TILT("Нахил вліво -> Камера", "CMD_CAMERA"),
    RIGHT_TILT("Нахил вправо -> Ліхтарик", "CMD_TORCH"),
    FORWARD_TILT("Нахил вперед -> Скріншот", "CMD_SCREENSHOT"),
    SHAKE("Струшування -> Тривога!", "CMD_ALARM")
}

enum class BleState { DISCONNECTED, SCANNING, CONNECTED }

enum class SyncStatus { IDLE, SYNCING, SUCCESS, ERROR }

data class MonitorState(
    // Сенсор та шумопоглинання (Л.Р. 1 + Л.Р. 7)
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val currentGesture: GestureType = GestureType.IDLE,
    val isSensorRunning: Boolean = false,
    val isNoiseFilterEnabled: Boolean = true,

    // BLE (Л.Р. 2)
    val bleState: BleState = BleState.DISCONNECTED,
    val foundDevices: List<String> = emptyList(),
    val connectedDevice: String? = null,

    // Хмара (Л.Р. 3)
    val syncStatus: SyncStatus = SyncStatus.IDLE,

    // Актуатори та зворотний зв'язок (Л.Р. 4)
    val isFlashlightOn: Boolean = false,
    val isAutoControlEnabled: Boolean = true,
    val remoteRelayOn: Boolean = false,

    // Локальний ML / TensorFlow Lite (Л.Р. 6)
    val aiClassLabel: String = "Збір вікна (0/20)...",
    val aiConfidence: Float = 0f,
    val isHighFreqDbMode: Boolean = false,

    // Інтеграція Dashboard та Smart-сценарії (Л.Р. 7)
    val recentRecords: List<SensorRecord> = emptyList(),
    val isCustomRuleEnabled: Boolean = true,
    val customXThreshold: Float = 10.0f,

    // Логи терміналу
    val terminalLogs: List<String> = emptyList()
)

sealed interface MonitorAction {
    data object StartSensor : MonitorAction
    data object StopSensor : MonitorAction
    data object ScanBleClick : MonitorAction
    data class ConnectDeviceClick(val deviceId: String) : MonitorAction
    data object DisconnectBleClick : MonitorAction
    data object ForceSyncClick : MonitorAction
    data object PollRemoteCommandClick : MonitorAction

    // Дії для актуаторів (Л.Р. 4)
    data class ToggleFlashlightClick(val enabled: Boolean) : MonitorAction
    data class ToggleAutoModeClick(val enabled: Boolean) : MonitorAction
    data object TestAlarmClick : MonitorAction

    // Дії для Smart-сценаріїв та шумопоглинання (Л.Р. 7)
    data class ToggleCustomRuleClick(val enabled: Boolean) : MonitorAction
    data class UpdateCustomThreshold(val threshold: Float) : MonitorAction
    data class ToggleNoiseFilterClick(val enabled: Boolean) : MonitorAction
}

sealed interface MonitorEvent {
    data class ShowToast(val message: String) : MonitorEvent
}