package com.example.gestureshortcutsapp.repository

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface CloudApi {
    // Запис телеметрії жестів у гілку /readings в Firebase
    @POST("readings.json")
    suspend fun uploadSensorData(@Body payload: SensorPayload): Response<Unit>

    // Читання стану дистанційного реле з гілки /control/relay в Firebase
    @GET("control/relay.json")
    suspend fun getRemoteRelayCommand(): Response<Boolean>
}