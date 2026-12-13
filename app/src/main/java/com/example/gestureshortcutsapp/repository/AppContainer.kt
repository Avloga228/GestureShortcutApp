package com.example.gestureshortcutsapp.repository

import android.content.Context

object AppContainer {
    @Volatile
    private var repository: SensorRepository? = null

    fun provideRepository(context: Context): SensorRepository {
        return repository ?: synchronized(this) {
            val db = AppDatabase.getInstance(context)
            val repo = SensorRepository(db.sensorDao())
            repository = repo
            repo
        }
    }
}