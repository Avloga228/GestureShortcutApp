package com.example.gestureshortcutsapp.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SensorRepository(private val dao: SensorDao) {
    // Ініціалізація Retrofit
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://appgestureshortcuts-76825-default-rtdb.europe-west1.firebasedatabase.app/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(CloudApi::class.java)

    // Потік історії для графіка на екрані Аналітики
    fun history(limit: Int = 50): Flow<List<SensorRecord>> = dao.latest(limit)

    // Offline-first збереження: 1) локально в Room -> 2) відправка в хмару
    suspend fun save(reading: SensorReading, uploadToCloud: Boolean = true): Result<Unit> =
        withContext(Dispatchers.IO) {
            val insertedId = try {
                val id = dao.insert(reading.toRecord()).toInt()
                dao.trimOldRecords(500)
                id
            } catch (e: Exception) {
                // Безпечна обробка помилки, якщо в пам'яті смартфона закінчилося місце
                return@withContext Result.failure(e)
            }

            if (!uploadToCloud) {
                return@withContext Result.success(Unit)
            }
            runCatching {
                val response = api.uploadSensorData(reading.toPayload())
                if (!response.isSuccessful) {
                    throw Exception("Помилка сервера: ${response.code()}")
                }
                dao.markSynced(insertedId)
                Unit
            }
        }

    // Довідправка всіх записів, накопичених без інтернету
    suspend fun syncPending(): Int = withContext(Dispatchers.IO) {
        var syncedCount = 0
        dao.unsynced().forEach { record ->
            val payload = SensorPayload(
                sensorType = record.gestureType,
                x = 0f,
                y = 0f,
                z = 0f,
                magnitude = record.sensorValue,
                actionTriggered = record.actionTriggered,
                timestamp = record.timestamp
            )
            runCatching {
                val response = api.uploadSensorData(payload)
                if (response.isSuccessful) {
                    dao.markSynced(record.id)
                    syncedCount++
                }
            }
        }
        syncedCount
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }

    suspend fun fetchRemoteRelayState(): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getRemoteRelayCommand()
            if (response.isSuccessful && response.body() != null) {
                response.body()!!
            } else {
                throw Exception("Помилка читання команди: ${response.code()}")
            }
        }
    }
}