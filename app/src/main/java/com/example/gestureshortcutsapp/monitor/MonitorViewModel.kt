package com.example.gestureshortcutsapp.monitor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestureshortcutsapp.helpers.MockBleScanner
import com.example.gestureshortcutsapp.helpers.SensorReader
import com.example.gestureshortcutsapp.repository.SensorReading
import com.example.gestureshortcutsapp.repository.SensorRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

class MonitorViewModel(app: Application) : AndroidViewModel(app) {
    // Помічники (Helpers)
    private val sensorReader = SensorReader(app)
    private val bleConnector = MockBleScanner()

    private val repository = SensorRepository()

    // State та Event (MVI)
    private val _state = MutableStateFlow(MonitorState())
    val state: StateFlow<MonitorState> = _state.asStateFlow()

    private val _events = Channel<MonitorEvent>()
    val events = _events.receiveAsFlow()

    private var sensorJob: Job? = null

    // Змінні для фільтрації жестів
    private var lastShakeTimestamp: Long = 0L
    private var lastGesture: GestureType = GestureType.IDLE

    // Єдиний вхід у ViewModel
    fun onAction(action: MonitorAction) {
        when (action) {
            MonitorAction.StartSensor -> startSensor()
            MonitorAction.StopSensor -> stopSensor()
            MonitorAction.ScanBleClick -> scanBleDevices()
            is MonitorAction.ConnectDeviceClick -> connectBleDevice(action.deviceId)
            MonitorAction.DisconnectBleClick -> disconnectBle()
            MonitorAction.ForceSyncClick -> forceSyncCurrentData()
        }
    }

    private fun startSensor() {
        if (sensorJob != null) return
        _state.update { it.copy(isSensorRunning = true) }

        sensorJob = viewModelScope.launch {
            sensorReader.readings().collect { v ->
                processSensorData(v[0], v[1], v[2])
            }
        }
    }

    private fun stopSensor() {
        sensorJob?.cancel()
        sensorJob = null
        _state.update { it.copy(isSensorRunning = false, currentGesture = GestureType.IDLE) }
    }

    private fun processSensorData(ax: Float, ay: Float, az: Float) {
        val now = System.currentTimeMillis()
        val mag = sqrt(ax * ax + ay * ay + az * az)
        val isStable = mag in 8.5f..11.2f

        val detectedGesture = when {
            mag > 12.5f -> { lastShakeTimestamp = now; GestureType.SHAKE }
            (now - lastShakeTimestamp) < 800L -> GestureType.SHAKE
            (ax > 6.5f) && (abs(ay) < 3.5f) && isStable -> GestureType.LEFT_TILT
            (ax < -6.5f) && (abs(ay) < 3.5f) && isStable -> GestureType.RIGHT_TILT
            (ay < 3.5f) && (az > 6.5f) && (abs(ax) < 3.5f) && isStable -> GestureType.FORWARD_TILT
            else -> GestureType.IDLE
        }

        _state.update { it.copy(x = ax, y = ay, z = az, currentGesture = detectedGesture) }

        // Якщо жест змінився на активний, відправляємо BLE команду
        if (detectedGesture != lastGesture && detectedGesture != GestureType.IDLE) {
            lastGesture = detectedGesture
            sendBleCommand(detectedGesture.command)

            // НОВЕ: Відправка в хмару при виявленні жесту (дельта-зміна)
            uploadDataToCloud(SensorReading(detectedGesture.name, ax, ay, az))
        } else if (detectedGesture == GestureType.IDLE) {
            lastGesture = GestureType.IDLE
        }
    }

    private fun forceSyncCurrentData() {
        val currentState = _state.value
        uploadDataToCloud(SensorReading(currentState.currentGesture.name, currentState.x, currentState.y, currentState.z))
    }

    private fun uploadDataToCloud(reading: SensorReading) {
        // Запуск фонової корутини
        viewModelScope.launch {
            _state.update { it.copy(syncStatus = SyncStatus.SYNCING) }
            logToTerminal("Відправка в хмару: ${reading.sensorType}...")

            repository.save(reading)
                .onSuccess {
                    _state.update { it.copy(syncStatus = SyncStatus.SUCCESS) }
                    logToTerminal("Успішно збережено в хмарі!")
                }
                .onFailure { error ->
                    // Випадок відсутності інтернету або помилки сервера
                    _state.update { it.copy(syncStatus = SyncStatus.ERROR) }
                    logToTerminal("Помилка хмари: ${error.message}")
                    _events.send(MonitorEvent.ShowToast("Помилка мережі. Статус: Pending"))
                }
        }
    }

    // --- BLE ЛОГІКА ---
    private fun scanBleDevices() {
        _state.update { it.copy(bleState = BleState.SCANNING, foundDevices = emptyList()) }
        logToTerminal("Пошук пристроїв...")

        viewModelScope.launch {
            bleConnector.scanDevices().collect { devices ->
                _state.update { it.copy(bleState = BleState.DISCONNECTED, foundDevices = devices) }
                logToTerminal("Знайдено: ${devices.size} пристрій")
            }
        }
    }

    private fun connectBleDevice(deviceId: String) {
        viewModelScope.launch {
            logToTerminal("Підключення до $deviceId...")
            val success = bleConnector.connect(deviceId)
            if (success) {
                _state.update { it.copy(bleState = BleState.CONNECTED, connectedDevice = deviceId) }
                logToTerminal("Успішно підключено!")
                _events.send(MonitorEvent.ShowToast("Підключено до хабу"))
            }
        }
    }

    private fun disconnectBle() {
        bleConnector.disconnect()
        _state.update { it.copy(bleState = BleState.DISCONNECTED, connectedDevice = null) }
        logToTerminal("Відключено")
    }

    private fun sendBleCommand(command: String) {
        if (_state.value.bleState == BleState.CONNECTED) {
            viewModelScope.launch {
                bleConnector.sendData(command)
                logToTerminal("Відправлено: $command")
            }
        }
    }

    private fun logToTerminal(msg: String) {
        _state.update {
            // Тримаємо останні 5 логів
            val newLogs = (it.terminalLogs + msg).takeLast(5)
            it.copy(terminalLogs = newLogs)
        }
    }
}