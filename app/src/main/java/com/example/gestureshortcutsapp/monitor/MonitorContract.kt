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
    // Дані сенсора
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val currentGesture: GestureType = GestureType.IDLE,
    val isSensorRunning: Boolean = false,

    // Дані BLE
    val bleState: BleState = BleState.DISCONNECTED,
    val foundDevices: List<String> = emptyList(),
    val connectedDevice: String? = null,
    val terminalLogs: List<String> = emptyList(),

    val syncStatus: SyncStatus = SyncStatus.IDLE
)

// Action - що зробив користувач
sealed interface MonitorAction {
    data object StartSensor : MonitorAction
    data object StopSensor : MonitorAction

    // BLE Actions
    data object ScanBleClick : MonitorAction
    data class ConnectDeviceClick(val deviceId: String) : MonitorAction
    data object DisconnectBleClick : MonitorAction

    data object ForceSyncClick : MonitorAction
}

// Event - разові події
sealed interface MonitorEvent {
    data class ShowToast(val message: String) : MonitorEvent
}