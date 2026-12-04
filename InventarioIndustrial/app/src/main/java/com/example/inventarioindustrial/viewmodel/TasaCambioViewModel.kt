package com.example.inventarioindustrial.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventarioindustrial.data.remote.mensajeDeError
import com.example.inventarioindustrial.data.repository.TasaCambio
import com.example.inventarioindustrial.data.repository.TasaCambioRepositorio
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoTasa(
    val cargando: Boolean = false,
    // null = no hay datos
    val tasa: TasaCambio? = null,
    val error: String? = null
)

class TasaCambioViewModel(
    private val repositorio: TasaCambioRepositorio
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoTasa(tasa = repositorio.ultimaGuardada()))
    val estado = _estado.asStateFlow()

    init {
        consultar()
    }

    fun consultar() {
        if (_estado.value.cargando) return
        _estado.update { it.copy(cargando = true, error = null) }

        viewModelScope.launch {
            try {
                val tasa = repositorio.consultar()
                _estado.update {
                    if (tasa == null) {
                        it.copy(cargando = false, error = "La fuente no entregó la tasa del peso colombiano.")
                    } else {
                        EstadoTasa(tasa = tasa)
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                _estado.update { it.copy(cargando = false, error = mensajeDeError(error)) }
            }
        }
    }
}
