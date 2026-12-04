package com.example.inventarioindustrial.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventarioindustrial.data.repository.InventarioRepositorio
import com.example.inventarioindustrial.data.repository.Resultado
import com.example.inventarioindustrial.model.FiltroStock
import com.example.inventarioindustrial.model.Material
import com.example.inventarioindustrial.model.Movimiento
import com.example.inventarioindustrial.model.Solicitud
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado de la consulta al servidor
sealed interface EstadoCarga {
    data object Cargando : EstadoCarga
    data object Listo : EstadoCarga
    data class Error(val mensaje: String) : EstadoCarga
}

// Formulario abierto: idMaterial = null significa material nuevo
data class EstadoFormulario(
    val idMaterial: Int?,
    // Foto recién tomada que todavía no se ha guardado
    val fotoNueva: String? = null,
    val codigoRepetido: Boolean = false,
    val error: String? = null
)

data class Aviso(val titulo: String, val mensaje: String)

// El ViewModel guarda el estado de las pantallas y le pide los datos al repositorio
class InventarioViewModel(
    private val repositorio: InventarioRepositorio
) : ViewModel() {

    // LISTA DE MATERIALES (copia local en Room)
    val materiales = repositorio.materiales.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _carga = MutableStateFlow<EstadoCarga>(EstadoCarga.Cargando)
    val carga = _carga.asStateFlow()

    // true mientras se está guardando algo: bloquea los botones para no enviar dos veces
    private val _ocupado = MutableStateFlow(false)
    val ocupado = _ocupado.asStateFlow()

    private val _aviso = MutableStateFlow<Aviso?>(null)
    val aviso = _aviso.asStateFlow()

    private val _formulario = MutableStateFlow<EstadoFormulario?>(null)
    val formulario = _formulario.asStateFlow()

    // BÚSQUEDA Y FILTROS
    private val _textoBusqueda = MutableStateFlow("")
    val textoBusqueda = _textoBusqueda.asStateFlow()

    private val _categoriaInicio = MutableStateFlow<String?>(null)
    val categoriaInicio = _categoriaInicio.asStateFlow()

    private val _categoriaAlmacen = MutableStateFlow<String?>(null)
    val categoriaAlmacen = _categoriaAlmacen.asStateFlow()

    private val _filtroStock = MutableStateFlow(FiltroStock.TODOS)
    val filtroStock = _filtroStock.asStateFlow()

    // SOLICITUD EN CURSO: id del material -> cantidad pedida
    private val _cantidadesSolicitud = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val cantidadesSolicitud = _cantidadesSolicitud.asStateFlow()

    init {
        // Si un material desaparece, también sale de la solicitud en curso
        viewModelScope.launch {
            repositorio.materiales.collect { lista ->
                val ids = lista.map { it.id }.toSet()
                _cantidadesSolicitud.update { cantidades -> cantidades.filterKeys { it in ids } }
            }
        }
    }

    // GET: se usa al iniciar sesión y en los botones "Actualizar" y "Reintentar"
    fun sincronizar() {
        viewModelScope.launch {
            _carga.value = EstadoCarga.Cargando
            val resultado = repositorio.sincronizar()
            _carga.value = if (resultado is Resultado.Error) {
                EstadoCarga.Error(resultado.mensaje)
            } else {
                EstadoCarga.Listo
            }
        }
    }

    fun cambiarBusqueda(texto: String) {
        _textoBusqueda.value = texto
    }

    fun cambiarCategoriaInicio(categoria: String?) {
        _categoriaInicio.value = categoria
    }

    fun cambiarCategoriaAlmacen(categoria: String?) {
        _categoriaAlmacen.value = categoria
    }

    fun cambiarFiltroStock(filtro: FiltroStock) {
        _filtroStock.value = filtro
    }

    // Sube la cantidad de 1 en 1 sin pasarse del stock
    fun aumentarCantidad(idMaterial: Int) {
        if (_ocupado.value) return
        val material = materiales.value.firstOrNull { it.id == idMaterial } ?: return
        val cantidadActual = _cantidadesSolicitud.value[idMaterial] ?: 0

        if (cantidadActual < material.stock) {
            _cantidadesSolicitud.value =
                _cantidadesSolicitud.value + (idMaterial to (cantidadActual + 1))
        }
    }

    // Baja la cantidad; si llega a 0 el material sale de la solicitud
    fun disminuirCantidad(idMaterial: Int) {
        if (_ocupado.value) return
        val cantidadActual = _cantidadesSolicitud.value[idMaterial] ?: 0

        if (cantidadActual > 1) {
            _cantidadesSolicitud.value =
                _cantidadesSolicitud.value + (idMaterial to (cantidadActual - 1))
        } else {
            _cantidadesSolicitud.value = _cantidadesSolicitud.value - idMaterial
        }
    }

    fun vaciarSolicitud() {
        _cantidadesSolicitud.value = emptyMap()
    }

    // CONFIRMAR PEDIDO: solo sale de la solicitud lo que el servidor aceptó
    fun confirmarSolicitud(idUsuario: Int) {
        val cantidades = _cantidadesSolicitud.value
        if (cantidades.isEmpty()) return

        ejecutar {
            val resultado = repositorio.confirmarSolicitud(cantidades, idUsuario)
            _cantidadesSolicitud.update { it - resultado.confirmados }

            val error = resultado.error
            _aviso.value = when {
                error == null -> Aviso("Solicitud realizada", "Se realizó su solicitud")
                resultado.confirmados.isEmpty() -> Aviso("No se realizó la solicitud", error)
                else -> Aviso(
                    "Solicitud incompleta",
                    "Se registraron ${resultado.confirmados.size} materiales. " +
                        "Los demás siguen en la solicitud. $error"
                )
            }
        }
    }

    // CONSULTAS
    fun observarMaterial(idMaterial: Int): Flow<Material?> =
        repositorio.observarMaterial(idMaterial)

    fun observarMovimientos(idMaterial: Int, idUsuario: Int): Flow<List<Movimiento>> =
        repositorio.observarMovimientos(idMaterial, idUsuario)

    fun observarSolicitudes(idUsuario: Int): Flow<List<Solicitud>> =
        repositorio.observarSolicitudes(idUsuario)

    // FORMULARIO
    fun abrirFormulario(idMaterial: Int?) {
        _formulario.value = EstadoFormulario(idMaterial)
    }

    fun cambiarFoto(ruta: String) {
        val actual = _formulario.value
        if (actual == null) {
            File(ruta).delete()
            return
        }
        actual.fotoNueva?.let { File(it).delete() }
        _formulario.value = actual.copy(fotoNueva = ruta)
    }

    // Al cancelar se borra la foto que se tomó y no se alcanzó a guardar
    fun cancelarFormulario() {
        if (_ocupado.value) return
        _formulario.value?.fotoNueva?.let { File(it).delete() }
        _formulario.value = null
    }

    fun limpiarErrorFormulario() {
        _formulario.update { it?.copy(codigoRepetido = false, error = null) }
    }

    // CREAR o EDITAR
    fun guardarMaterial(material: Material) {
        val formularioActual = _formulario.value ?: return
        val esNuevo = formularioActual.idMaterial == null

        ejecutar {
            limpiarErrorFormulario()
            val resultado = if (esNuevo) {
                repositorio.agregarMaterial(material)
            } else {
                repositorio.actualizarMaterial(material)
            }

            when (resultado) {
                Resultado.Exito -> {
                    _formulario.value = null
                    _aviso.value = Aviso(
                        "Material guardado",
                        "${material.descripcion} quedó registrado en el servidor."
                    )
                }
                Resultado.CodigoRepetido ->
                    _formulario.update { it?.copy(codigoRepetido = true) }
                is Resultado.Error ->
                    _formulario.update { it?.copy(error = resultado.mensaje) }
            }
        }
    }

    // ELIMINAR: alTerminar solo se llama si el servidor lo eliminó
    fun eliminarMaterial(idMaterial: Int, alTerminar: () -> Unit) {
        ejecutar {
            val resultado = repositorio.eliminarMaterial(idMaterial)
            if (resultado is Resultado.Error) {
                _aviso.value = Aviso("No se eliminó", resultado.mensaje)
            } else {
                alTerminar()
            }
        }
    }

    // INGRESO DE STOCK
    fun ingresarStock(idMaterial: Int, cantidad: Int, idUsuario: Int) {
        ejecutar {
            val resultado = repositorio.ingresarStock(idMaterial, cantidad, idUsuario)
            _aviso.value = if (resultado is Resultado.Error) {
                Aviso("No se registró el ingreso", resultado.mensaje)
            } else {
                Aviso("Ingreso registrado", "El stock se actualizó en el servidor.")
            }
        }
    }

    fun cargarEjemplos() {
        ejecutar {
            val resultado = repositorio.cargarEjemplos()
            if (resultado is Resultado.Error) {
                _aviso.value = Aviso("No se cargaron los ejemplos", resultado.mensaje)
            }
        }
    }

    fun cerrarAviso() {
        _aviso.value = null
    }

    // Al cambiar de usuario no debe quedar nada del anterior
    fun limpiarDatosDeSesion() {
        _cantidadesSolicitud.value = emptyMap()
        _textoBusqueda.value = ""
        _categoriaInicio.value = null
        _categoriaAlmacen.value = null
        _filtroStock.value = FiltroStock.TODOS
        _formulario.value = null
        _aviso.value = null
    }

    // Ejecuta una sola operación de escritura a la vez
    private fun ejecutar(operacion: suspend () -> Unit) {
        if (_ocupado.value) return
        _ocupado.value = true

        viewModelScope.launch {
            try {
                operacion()
            } finally {
                _ocupado.value = false
            }
        }
    }
}
