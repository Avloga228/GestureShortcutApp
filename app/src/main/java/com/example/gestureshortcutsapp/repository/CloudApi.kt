package com.example.gestureshortcutsapp.repository

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface CloudApi {
    // Імітація відправки даних на сервер
    @POST("posts")
    suspend fun uploadSensorData(@Body payload: SensorPayload): Response<Unit>

    @GET("todos/1")
    suspend fun getRemoteRelayCommand(): Response<RemoteCommandResponse>
}