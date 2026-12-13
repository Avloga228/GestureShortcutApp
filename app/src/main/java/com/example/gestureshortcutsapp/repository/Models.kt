package com.example.gestureshortcutsapp.repository

import com.google.gson.annotations.SerializedName

data class SensorReading(
    val sensorType: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val magnitude: Float = 9.81f,
    val actionTriggered: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class SensorPayload(
    @SerializedName("type") val sensorType: String,
    @SerializedName("x_axis") val x: Float,
    @SerializedName("y_axis") val y: Float,
    @SerializedName("z_axis") val z: Float,
    @SerializedName("magnitude") val magnitude: Float,
    @SerializedName("action_triggered") val actionTriggered: Boolean,
    @SerializedName("timestamp") val timestamp: Long
)

fun SensorReading.toPayload() = SensorPayload(
    sensorType = this.sensorType,
    x = this.x,
    y = this.y,
    z = this.z,
    magnitude = this.magnitude,
    actionTriggered = this.actionTriggered,
    timestamp = this.timestamp
)

fun SensorReading.toRecord() = SensorRecord(
    timestamp = this.timestamp,
    sensorValue = this.magnitude,
    gestureType = this.sensorType,
    actionTriggered = this.actionTriggered,
    synced = false
)