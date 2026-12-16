package com.example.gestureshortcutsapp.repository

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SensorDao {
    @Insert
    suspend fun insert(record: SensorRecord): Long

    // Отримання останніх N записів для графіка та віджета Dashboard
    @Query("SELECT * FROM sensor_records ORDER BY timestamp DESC LIMIT :limit")
    fun latest(limit: Int = 50): Flow<List<SensorRecord>>

    // Отримання записів, які ще не відправлені в хмару
    @Query("SELECT * FROM sensor_records WHERE synced = 0")
    suspend fun unsynced(): List<SensorRecord>

    // Позначення запису як синхронізованого
    @Query("UPDATE sensor_records SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Int): Int

    // Автоматичне очищення найстаріших записів (захист від переповнення пам'яті)
    @Query("DELETE FROM sensor_records WHERE id NOT IN (SELECT id FROM sensor_records ORDER BY timestamp DESC LIMIT :maxRows)")
    suspend fun trimOldRecords(maxRows: Int = 500): Int

    // Повне очищення історії
    @Query("DELETE FROM sensor_records")
    suspend fun clearAll(): Int
}