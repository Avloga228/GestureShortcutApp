package com.example.gestureshortcutsapp.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SensorRepository {
    // Ініціалізація Retrofit
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://appgestureshortcuts-76825-default-rtdb.europe-west1.firebasedatabase.app/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(CloudApi::class.java)

    // Метод збереження, який викликатиме моя ViewModel
    suspend fun save(reading: SensorReading): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = reading.toPayload()
            val response = api.uploadSensorData(payload)
            if (!response.isSuccessful) {
                throw Exception("Помилка сервера: ${response.code()}")
            }
        }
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