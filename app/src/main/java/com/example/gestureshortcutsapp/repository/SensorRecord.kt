package com.example.gestureshortcutsapp.repository

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sensor_records")
data class SensorRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val sensorValue: Float,
    val gestureType: String,
    val actionTriggered: Boolean,
    val synced: Boolean = false
)