package com.example.inventarioindustrial.data.repository

import android.content.Context
import com.example.inventarioindustrial.data.remote.TasaCambioApi

// Valor del dólar en pesos colombianos y cuándo lo publicó la fuente
data class TasaCambio(
    val pesosPorDolar: Double,
    val actualizado: Long
)

class TasaCambioRepositorio(
    contexto: Context,
    private val api: TasaCambioApi
) {
    // La última tasa consultada se guarda para mostrarla si no hay internet
    private val preferencias =
        contexto.applicationContext.getSharedPreferences("tasa_cambio", Context.MODE_PRIVATE)

    fun ultimaGuardada(): TasaCambio? {
        val valor = preferencias.getFloat("valor", 0f)
        if (valor <= 0f) return null
        return TasaCambio(valor.toDouble(), preferencias.getLong("actualizado", 0L))
    }

    // Devuelve null si la respuesta no trae la tasa; lanza error si falla la red
    suspend fun consultar(): TasaCambio? {
        val respuesta = api.consultarDolar()
        val valor = respuesta.rates?.get("COP")

        if (respuesta.result != "success" || valor == null || valor <= 0) return null

        val tasa = TasaCambio(valor, (respuesta.actualizado ?: 0L) * 1000)
        preferencias.edit()
            .putFloat("valor", tasa.pesosPorDolar.toFloat())
            .putLong("actualizado", tasa.actualizado)
            .apply()
        return tasa
    }
}
