package com.example.gestureshortcutsapp.helpers

import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

// Інтерфейс згідно з вимогами Л.Р. №2
interface IBleConnector {
    fun scanDevices(): Flow<List<String>>
    suspend fun connect(deviceId: String): Boolean
    fun disconnect()
    suspend fun sendData(data: String): Boolean
}

class MockBleScanner : IBleConnector {
    private val tag = "BLE_MOCK"
    private var isConnected = false

    // Імітація сканування: затримка 2 секунди, потім "знаходимо" віртуальний хаб
    override fun scanDevices(): Flow<List<String>> = flow {
        Log.d(tag, "Початок сканування BLE пристроїв...")
        delay(2000)
        val mockDevices = listOf("Smart Desk Hub (MAC: 00:11:22:33:AA:BB)")
        Log.d(tag, "Знайдено пристрої: $mockDevices")
        emit(mockDevices)
    }

    override suspend fun connect(deviceId: String): Boolean {
        Log.d(tag, "Спроба підключення до: $deviceId")
        delay(1000) // Імітація часу підключення
        isConnected = true
        Log.d(tag, "Успішно підключено до $deviceId")
        return true
    }

    override fun disconnect() {
        isConnected = false
        Log.d(tag, "Пристрій відключено")
    }

    override suspend fun sendData(data: String): Boolean {
        if (!isConnected) {
            Log.e(tag, "Помилка відправки: пристрій не підключено")
            return false
        }
        delay(300) // Імітація часу передачі пакету
        Log.d(tag, "BLE_TX -> Відправлено пакет: [$data]")
        return true
    }
}