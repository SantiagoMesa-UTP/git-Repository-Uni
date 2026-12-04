package com.example.inventarioindustrial.data.remote

import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Configuración de Retrofit para las dos APIs
object ClienteRetrofit {

    private const val URL_MATERIALES = "https://6b06196557fa1297bb557153.mockapi.io/Inventario/"
    private const val URL_TASA_CAMBIO = "https://open.er-api.com/"

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        // Muestra en Logcat el método, la dirección y el código de cada petición
        .addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
        .build()

    private fun crearRetrofit(urlBase: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(urlBase)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val materialesApi: MaterialesApi by lazy {
        crearRetrofit(URL_MATERIALES).create(MaterialesApi::class.java)
    }

    val tasaCambioApi: TasaCambioApi by lazy {
        crearRetrofit(URL_TASA_CAMBIO).create(TasaCambioApi::class.java)
    }
}

// Convierte un error técnico en un mensaje que el usuario entienda
fun mensajeDeError(error: Throwable): String {
    return when (error) {
        is IOException -> "Sin conexión a internet. Revisa la red e inténtalo de nuevo."
        is HttpException -> "El servidor respondió con un error (${error.code()}). Inténtalo de nuevo."
        else -> "No se pudo completar la operación. Inténtalo de nuevo."
    }
}
