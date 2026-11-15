package com.example.gestureshortcutsapp.repository

import com.google.gson.annotations.SerializedName

// Модель, з якою працює моя ViewModel
data class SensorReading(
    val sensorType: String,
    val x: Float,
    val y: Float,
    val z: Float
)

// Модель для відправки в хмару (JSON)
data class SensorPayload(
    @SerializedName("type") val sensorType: String,
    @SerializedName("x_axis") val x: Float,
    @SerializedName("y_axis") val y: Float,
    @SerializedName("z_axis") val z: Float,
    @SerializedName("timestamp") val timestamp: Long = System.currentTimeMillis()
)

// Функція-мапер для швидкого перетворення
fun SensorReading.toPayload() = SensorPayload(
    sensorType = this.sensorType,
    x = this.x,
    y = this.y,
    z = this.z
)

data class RemoteCommandResponse(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("completed") val relayEnabled: Boolean
)