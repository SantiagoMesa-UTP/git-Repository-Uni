package com.example.inventarioindustrial.data.session

import android.content.Context

// Recuerda qué usuario tiene la sesión abierta, aunque se cierre la app
class SesionPreferencias(contexto: Context) {

    private val preferencias =
        contexto.applicationContext.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    fun idUsuario(): Int? {
        val id = preferencias.getInt("idUsuario", 0)
        return if (id > 0) id else null
    }

    fun guardar(idUsuario: Int) {
        preferencias.edit().putInt("idUsuario", idUsuario).apply()
    }

    fun cerrar() {
        preferencias.edit().remove("idUsuario").apply()
    }
}
