package com.example.inventarioindustrial.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.inventarioindustrial.data.local.InventarioBaseDatos
import com.example.inventarioindustrial.data.remote.ClienteRetrofit
import com.example.inventarioindustrial.data.repository.InventarioRepositorio
import com.example.inventarioindustrial.data.repository.TasaCambioRepositorio
import com.example.inventarioindustrial.data.repository.UsuarioRepositorio
import com.example.inventarioindustrial.data.session.SesionPreferencias

// La Factory le entrega a cada ViewModel su repositorio cuando Android lo crea
class InventarioViewModelFactory(
    contexto: Context
) : ViewModelProvider.Factory {

    private val aplicacion = contexto.applicationContext

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val baseDatos = InventarioBaseDatos.obtenerBaseDatos(aplicacion)

        val viewModel: ViewModel = when (modelClass) {
            InventarioViewModel::class.java -> InventarioViewModel(
                InventarioRepositorio(baseDatos, ClienteRetrofit.materialesApi)
            )
            SesionViewModel::class.java -> SesionViewModel(
                UsuarioRepositorio(baseDatos.usuarioDao(), SesionPreferencias(aplicacion))
            )
            TasaCambioViewModel::class.java -> TasaCambioViewModel(
                TasaCambioRepositorio(aplicacion, ClienteRetrofit.tasaCambioApi)
            )
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
        return viewModel as T
    }
}
