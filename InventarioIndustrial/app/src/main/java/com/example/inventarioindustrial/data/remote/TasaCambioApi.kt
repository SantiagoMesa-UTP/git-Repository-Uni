package com.example.inventarioindustrial.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET

// Respuesta de la API externa de tasas de cambio
data class TasaCambioDto(
    val result: String? = null,
    @SerializedName("time_last_update_unix")
    val actualizado: Long? = null,
    val rates: Map<String, Double>? = null
)

// Segunda API (externa e independiente): cuántos pesos colombianos vale un dólar
interface TasaCambioApi {

    @GET("v6/latest/USD")
    suspend fun consultarDolar(): TasaCambioDto
}
