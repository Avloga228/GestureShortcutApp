package com.example.gestureshortcutsapp.monitor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestureshortcutsapp.helpers.DecisionEngine
import com.example.gestureshortcutsapp.helpers.GestureClassifier
import com.example.gestureshortcutsapp.helpers.MockBleScanner
import com.example.gestureshortcutsapp.helpers.SensorReader
import com.example.gestureshortcutsapp.helpers.SmartActuator
import com.example.gestureshortcutsapp.repository.AppContainer
import com.example.gestureshortcutsapp.repository.SensorReading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

class MonitorViewModel(app: Application) : AndroidViewModel(app) {

    // Залежності через Manual DI (AppContainer) та модулі системи
    private val sensorReader = SensorReader(app)
    private val bleConnector = MockBleScanner()
    private val smartActuator = SmartActuator(app)
    private val decisionEngine = DecisionEngine()
    private val gestureClassifier = GestureClassifier(app)
    private val repository = AppContainer.provideRepository(app)

    private val _state = MutableStateFlow(MonitorState())
    val state: StateFlow<MonitorState> = _state.asStateFlow()

    private val _events = Channel<MonitorEvent>()
    val events = _events.receiveAsFlow()

    private var sensorJob: Job? = null
    private var pollingJob: Job? = null
    private var autoFlashOffJob: Job? = null

    private var lastShakeTimestamp: Long = 0L
    private var lastGesture: GestureType = GestureType.IDLE
    private var lastCustomRuleTime: Long = 0L

    // Змінні Low-Pass фільтра для шумопоглинання (Л.Р. 7)
    private var filteredX: Float = 0f
    private var filteredY: Float = 9.81f
    private var filteredZ: Float = 0f
    private var isFilterInitialized = false

    // Контроль дельта-запису у БД Room (Л.Р. 5 + Л.Р. 6)
    private var lastSavedMagnitude: Float = 9.81f
    private var lastDbSaveTime: Long = 0L
    private var dbSaveIntervalMs: Long = 300L

    // Кільцевий буфер на останні 20 вимірів акселерометра для TFLite (Л.Р. 6)
    private val windowSize = 20
    private val circularBuffer = ArrayDeque<FloatArray>(windowSize)
    private var sampleCounter = 0
    private var lastAiAnomalyTime = 0L

    init {
        // Підписка на останні 5 записів із БД Room для віджета Dashboard (Л.Р. 7)
        viewModelScope.launch {
            repository.history(5).collect { latestFive ->
                _state.update { it.copy(recentRecords = latestFive) }
            }
        }
    }

    fun onAction(action: MonitorAction) {
        when (action) {
            MonitorAction.StartSensor -> startMonitoring()
            MonitorAction.StopSensor -> stopMonitoring()
            MonitorAction.ScanBleClick -> scanBleDevices()
            is MonitorAction.ConnectDeviceClick -> connectBleDevice(action.deviceId)
            MonitorAction.DisconnectBleClick -> disconnectBle()
            MonitorAction.ForceSyncClick -> forceSyncCurrentData()
            MonitorAction.PollRemoteCommandClick -> checkRemoteRelayOnce()

            is MonitorAction.ToggleFlashlightClick -> setFlashlightState(action.enabled, isManual = true)
            is MonitorAction.ToggleAutoModeClick -> {
                _state.update { it.copy(isAutoControlEnabled = action.enabled) }
                logToTerminal("Авторежим актуаторів: ${if (action.enabled) "УВІМК" else "ВИМК"}")
            }
            MonitorAction.TestAlarmClick -> {
                smartActuator.triggerAlarm()
                logToTerminal("Manual: Тест вібросигналу")
            }

            // Smart-сценарії та фільтрація шумів (Л.Р. 7)
            is MonitorAction.ToggleCustomRuleClick -> {
                _state.update { it.copy(isCustomRuleEnabled = action.enabled) }
                logToTerminal("Smart-сценарій: ${if (action.enabled) "УВІМК" else "ВИМК"}")
            }
            is MonitorAction.UpdateCustomThreshold -> {
                _state.update { it.copy(customXThreshold = action.threshold) }
            }
            is MonitorAction.ToggleNoiseFilterClick -> {
                _state.update { it.copy(isNoiseFilterEnabled = action.enabled) }
                logToTerminal("Фільтр шумів (LPF): ${if (action.enabled) "УВІМК" else "ВИМК"}")
            }
        }
    }

    private fun startMonitoring() {
        if (sensorJob == null) {
            _state.update { it.copy(isSensorRunning = true) }
            sensorJob = viewModelScope.launch {
                sensorReader.readings().collect { v ->
                    processSensorData(v[0], v[1], v[2])
                }
            }
        }

        if (pollingJob == null) {
            pollingJob = viewModelScope.launch {
                while (isActive) {
                    checkRemoteRelayOnce(silent = true)
                    delay(5000L)
                }
            }
        }
    }

    private fun stopMonitoring() {
        sensorJob?.cancel()
        sensorJob = null
        pollingJob?.cancel()
        pollingJob = null
        autoFlashOffJob?.cancel()

        if (_state.value.isFlashlightOn) {
            smartActuator.toggleFlashlight(false)
        }
        _state.update {
            it.copy(
                isSensorRunning = false,
                currentGesture = GestureType.IDLE,
                isFlashlightOn = false
            )
        }
    }

    private fun processSensorData(rawX: Float, rawY: Float, rawZ: Float) {
        val now = System.currentTimeMillis()
        val currentState = _state.value

        // 0. Шумопоглинання (Low-Pass Filter) для захисту від хибних спрацювань (Л.Р. 7)
        val ax: Float
        val ay: Float
        val az: Float
        if (currentState.isNoiseFilterEnabled) {
            if (!isFilterInitialized) {
                filteredX = rawX
                filteredY = rawY
                filteredZ = rawZ
                isFilterInitialized = true
            } else {
                val alpha = 0.65f
                filteredX = alpha * filteredX + (1f - alpha) * rawX
                filteredY = alpha * filteredY + (1f - alpha) * rawY
                filteredZ = alpha * filteredZ + (1f - alpha) * rawZ
            }
            ax = filteredX
            ay = filteredY
            az = filteredZ
        } else {
            ax = rawX
            ay = rawY
            az = rawZ
        }

        val mag = sqrt(ax * ax + ay * ay + az * az)
        val isStable = mag in 8.5f..11.2f
        val shakeThreshold = 17.5f

        // 1. Оновлення кільцевого буфера (Circular Buffer) для TensorFlow Lite (Л.Р. 6)
        if (circularBuffer.size == windowSize) {
            circularBuffer.removeFirst()
        }
        circularBuffer.addLast(floatArrayOf(ax, ay, az))
        sampleCounter++

        if (circularBuffer.size < windowSize) {
            _state.update {
                it.copy(aiClassLabel = "Збір вікна (${circularBuffer.size}/$windowSize)...")
            }
        } else if (sampleCounter % 5 == 0) {
            val windowSnapshot = FloatArray(windowSize * 3)
            circularBuffer.forEachIndexed { idx, triple ->
                windowSnapshot[idx * 3] = triple[0]
                windowSnapshot[idx * 3 + 1] = triple[1]
                windowSnapshot[idx * 3 + 2] = triple[2]
            }
            runAiInference(windowSnapshot, now)
        }

        // 2. Базове розпізнавання жестів (Л.Р. 1)
        val detectedGesture = when {
            mag > shakeThreshold -> { lastShakeTimestamp = now; GestureType.SHAKE }
            (now - lastShakeTimestamp) < 800L -> GestureType.SHAKE
            (ax > 6.5f) && (abs(ay) < 3.5f) && isStable -> GestureType.LEFT_TILT
            (ax < -6.5f) && (abs(ay) < 3.5f) && isStable -> GestureType.RIGHT_TILT
            (ay < 3.5f) && (az > 6.5f) && (abs(ax) < 3.5f) && isStable -> GestureType.FORWARD_TILT
            else -> GestureType.IDLE
        }

        _state.update { it.copy(x = ax, y = ay, z = az, currentGesture = detectedGesture) }

        // 3. Перевірка користувацького Smart-сценарію: "Якщо |X| > поріг, увімкнути вібрацію" (Л.Р. 7)
        if (currentState.isCustomRuleEnabled &&
            abs(ax) > currentState.customXThreshold &&
            (now - lastCustomRuleTime) > 2500L
        ) {
            lastCustomRuleTime = now
            lastSavedMagnitude = mag
            lastDbSaveTime = now

            smartActuator.triggerAlarm()
            sendBleCommand("CMD_SMART_RULE_X")
            logToTerminal("Smart-сценарій: |X|=${"%.1f".format(abs(ax))} > ${"%.1f".format(currentState.customXThreshold)} -> Вібрація!")

            uploadDataToCloud(
                SensorReading(
                    sensorType = "SMART_RULE_X",
                    x = ax,
                    y = ay,
                    z = az,
                    magnitude = mag,
                    actionTriggered = true,
                    timestamp = now
                )
            )
            return
        }

        val isGestureChanged = detectedGesture != lastGesture && detectedGesture != GestureType.IDLE
        val deltaMag = abs(mag - lastSavedMagnitude)
        val isSignificantDelta = deltaMag > 1.2f && (now - lastDbSaveTime) > dbSaveIntervalMs

        if (isGestureChanged) {
            lastGesture = detectedGesture
            lastSavedMagnitude = mag
            lastDbSaveTime = now

            sendBleCommand(detectedGesture.command)

            val decision = decisionEngine.evaluate(
                gesture = detectedGesture,
                xValue = ax,
                magnitude = mag,
                shakeThreshold = shakeThreshold,
                isAutoControlEnabled = currentState.isAutoControlEnabled,
                isCustomRuleEnabled = false,
                customXThreshold = currentState.customXThreshold
            )

            val actuatorActivated = decision.triggerAlarmVibration ||
                    decision.triggerShortHaptic ||
                    decision.activateFlashlight

            uploadDataToCloud(
                SensorReading(
                    sensorType = detectedGesture.name,
                    x = ax,
                    y = ay,
                    z = az,
                    magnitude = mag,
                    actionTriggered = actuatorActivated,
                    timestamp = now
                )
            )

            if (decision.triggerAlarmVibration) {
                smartActuator.triggerAlarm()
                logToTerminal("АВТО-ТРИВОГА: Вібрація + Ліхтарик")
            } else if (decision.triggerShortHaptic) {
                smartActuator.triggerHapticClick()
                logToTerminal("Відгук: ${decision.reason}")
            }

            if (decision.activateFlashlight) {
                triggerTimedFlashlight()
            }
        } else {
            if (detectedGesture == GestureType.IDLE) {
                lastGesture = GestureType.IDLE
            }
            if (isSignificantDelta) {
                lastSavedMagnitude = mag
                lastDbSaveTime = now
                viewModelScope.launch {
                    repository.save(
                        reading = SensorReading(
                            sensorType = detectedGesture.name,
                            x = ax,
                            y = ay,
                            z = az,
                            magnitude = mag,
                            actionTriggered = false,
                            timestamp = now
                        ),
                        uploadToCloud = false
                    )
                }
            }
        }
    }

    // Запуск ML-прогнозу у фоновому CPU-потоці Dispatchers.Default (Л.Р. 6)
    private fun runAiInference(windowInput: FloatArray, now: Long) {
        viewModelScope.launch {
            val prediction = withContext(Dispatchers.Default) {
                gestureClassifier.classify(windowInput)
            }

            val highFreq = prediction.label == "ACTIVE_MOTION" && prediction.confidence >= 0.70f
            dbSaveIntervalMs = if (highFreq) 100L else 300L

            _state.update {
                it.copy(
                    aiClassLabel = prediction.label,
                    aiConfidence = prediction.confidence,
                    isHighFreqDbMode = highFreq
                )
            }

            if (prediction.label == "ANOMALY_SHAKE" &&
                prediction.confidence >= 0.75f &&
                _state.value.isAutoControlEnabled &&
                (now - lastAiAnomalyTime) > 3500L
            ) {
                lastAiAnomalyTime = now
                smartActuator.triggerAlarm()
                triggerTimedFlashlight()
                val pct = (prediction.confidence * 100).toInt()
                logToTerminal("AI-ТРИВОГА: Аномалія ($pct%) -> Актуатор!")
            }
        }
    }

    private fun triggerTimedFlashlight() {
        setFlashlightState(true, isManual = false)
        autoFlashOffJob?.cancel()
        autoFlashOffJob = viewModelScope.launch {
            delay(3000L)
            setFlashlightState(false, isManual = false)
        }
    }

    private fun setFlashlightState(enabled: Boolean, isManual: Boolean) {
        val actualState = smartActuator.toggleFlashlight(enabled)
        _state.update { it.copy(isFlashlightOn = actualState) }
        val prefix = if (isManual) "Manual" else "Auto"
        logToTerminal("$prefix: Ліхтарик ${if (actualState) "УВІМКНЕНО" else "ВИМКНЕНО"}")
    }

    private fun checkRemoteRelayOnce(silent: Boolean = false) {
        viewModelScope.launch {
            repository.fetchRemoteRelayState()
                .onSuccess { remoteState ->
                    val previous = _state.value.remoteRelayOn
                    _state.update { it.copy(remoteRelayOn = remoteState, syncStatus = SyncStatus.SUCCESS) }
                    if (!silent || previous != remoteState) {
                        logToTerminal("Cloud-to-Device: Реле = ${if (remoteState) "ON" else "OFF"}")
                    }
                }
                .onFailure {
                    _state.update { it.copy(syncStatus = SyncStatus.ERROR) }
                    if (!silent) {
                        _events.send(MonitorEvent.ShowToast("Не вдалося отримати команду з хмари"))
                    }
                }
        }
    }

    private fun scanBleDevices() {
        _state.update { it.copy(bleState = BleState.SCANNING, foundDevices = emptyList()) }
        logToTerminal("Пошук BLE пристроїв...")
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
            if (bleConnector.connect(deviceId)) {
                _state.update { it.copy(bleState = BleState.CONNECTED, connectedDevice = deviceId) }
                logToTerminal("BLE підключено!")
                _events.send(MonitorEvent.ShowToast("Підключено до хабу"))
            }
        }
    }

    private fun disconnectBle() {
        bleConnector.disconnect()
        _state.update { it.copy(bleState = BleState.DISCONNECTED, connectedDevice = null) }
        logToTerminal("BLE відключено")
    }

    private fun sendBleCommand(command: String) {
        if (_state.value.bleState == BleState.CONNECTED) {
            viewModelScope.launch {
                bleConnector.sendData(command)
                logToTerminal("BLE TX: $command")
            }
        }
    }

    private fun forceSyncCurrentData() {
        val s = _state.value
        val mag = sqrt(s.x * s.x + s.y * s.y + s.z * s.z)
        uploadDataToCloud(SensorReading(s.currentGesture.name, s.x, s.y, s.z, magnitude = mag))
    }

    private fun uploadDataToCloud(reading: SensorReading) {
        viewModelScope.launch {
            _state.update { it.copy(syncStatus = SyncStatus.SYNCING) }
            repository.save(reading, uploadToCloud = true)
                .onSuccess {
                    _state.update { it.copy(syncStatus = SyncStatus.SUCCESS) }
                    logToTerminal("Cloud TX: ${reading.sensorType} збережено")
                }
                .onFailure {
                    _state.update { it.copy(syncStatus = SyncStatus.ERROR) }
                    logToTerminal("Cloud: Збережено локально (Pending)")
                }
        }
    }

    private fun logToTerminal(msg: String) {
        _state.update {
            val newLogs = (it.terminalLogs + msg).takeLast(6)
            it.copy(terminalLogs = newLogs)
        }
    }

    override fun onCleared() {
        gestureClassifier.close()
        super.onCleared()
    }
}