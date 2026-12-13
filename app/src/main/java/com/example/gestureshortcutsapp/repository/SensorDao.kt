package com.example.gestureshortcutsapp.repository

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SensorDao {
    @Insert
    suspend fun insert(record: SensorRecord): Long

    // Отримання останніх 50 записів для побудови графіка в реальному часі
    @Query("SELECT * FROM sensor_records ORDER BY timestamp DESC LIMIT :limit")
    fun latest(limit: Int = 50): Flow<List<SensorRecord>>

    // Отримання записів, які ще не відправлені в хмару
    @Query("SELECT * FROM sensor_records WHERE synced = 0")
    suspend fun unsynced(): List<SensorRecord>

    // Позначення запису як синхронізованого (повертає кількість оновлених рядків)
    @Query("UPDATE sensor_records SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Int): Int

    // Очищення історії (повертає кількість видалених рядків)
    @Query("DELETE FROM sensor_records")
    suspend fun clearAll(): Int
}