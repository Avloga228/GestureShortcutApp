package com.example.gestureshortcutsapp.monitor

enum class GestureType(val title: String, val command: String) {
    IDLE("Спокій (Idle)", "NONE"),
    LEFT_TILT("Нахил вліво", "CMD_CAMERA"),
    RIGHT_TILT("Нахил вправо", "CMD_SETTINGS"),
    FORWARD_TILT("Нахил вперед", "CMD_BROWSER"),
    SHAKE("Струшування", "CMD_TORCH")
}

enum class BleState { DISCONNECTED, SCANNING, CONNECTED }

// State - стан екрана
enum class SyncStatus { IDLE, SYNCING, SUCCESS, ERROR }

data class MonitorState(
    // Сенсор (Л.Р. 1)
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val currentGesture: GestureType = GestureType.IDLE,
    val isSensorRunning: Boolean = false,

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

    // Логи терміналу
    val terminalLogs: List<String> = emptyList()
)

// Action - що зробив користувач
sealed interface MonitorAction {
    // Життєвий цикл сенсора
    data object StartSensor : MonitorAction
    data object StopSensor : MonitorAction

    // Дії BLE
    data object ScanBleClick : MonitorAction
    data class ConnectDeviceClick(val deviceId: String) : MonitorAction
    data object DisconnectBleClick : MonitorAction

    // Дії Хмари
    data object ForceSyncClick : MonitorAction
    data object PollRemoteCommandClick : MonitorAction

    // Дії Manual Control (Л.Р. 4)
    data class ToggleFlashlightClick(val enabled: Boolean) : MonitorAction
    data class ToggleAutoModeClick(val enabled: Boolean) : MonitorAction
    data object TestAlarmClick : MonitorAction
}

// Event - разові події
sealed interface MonitorEvent {
    data class ShowToast(val message: String) : MonitorEvent
}