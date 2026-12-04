package com.example.inventarioindustrial.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventarioindustrial.data.repository.UsuarioRepositorio
import com.example.inventarioindustrial.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoSesion(
    // true mientras se revisa si había una sesión abierta
    val comprobando: Boolean = true,
    val usuario: Usuario? = null,
    val ingresando: Boolean = false,
    val error: String? = null
)

class SesionViewModel(
    private val repositorio: UsuarioRepositorio
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoSesion())
    val estado = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val usuario = repositorio.usuarioConSesion()
            _estado.value = EstadoSesion(comprobando = false, usuario = usuario)
        }
    }

    fun iniciarSesion(usuario: String, clave: String) {
        if (_estado.value.ingresando) return
        _estado.update { it.copy(ingresando = true, error = null) }

        viewModelScope.launch {
            val encontrado = repositorio.iniciarSesion(usuario, clave)
            _estado.value = if (encontrado == null) {
                EstadoSesion(comprobando = false, error = "Usuario o contraseña incorrectos")
            } else {
                EstadoSesion(comprobando = false, usuario = encontrado)
            }
        }
    }

    fun limpiarError() {
        _estado.update { it.copy(error = null) }
    }

    fun cerrarSesion() {
        repositorio.cerrarSesion()
        _estado.value = EstadoSesion(comprobando = false)
    }
}
