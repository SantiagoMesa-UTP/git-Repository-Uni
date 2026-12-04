package com.example.inventarioindustrial.data.repository

import androidx.room.withTransaction
import com.example.inventarioindustrial.data.local.InventarioBaseDatos
import com.example.inventarioindustrial.data.local.MaterialEntidad
import com.example.inventarioindustrial.data.local.MovimientoEntidad
import com.example.inventarioindustrial.data.local.SolicitudEntidad
import com.example.inventarioindustrial.data.local.SolicitudItemEntidad
import com.example.inventarioindustrial.data.materialesIniciales
import com.example.inventarioindustrial.data.remote.MaterialDto
import com.example.inventarioindustrial.data.remote.MaterialesApi
import com.example.inventarioindustrial.data.remote.mensajeDeError
import com.example.inventarioindustrial.model.LineaSolicitud
import com.example.inventarioindustrial.model.Material
import com.example.inventarioindustrial.model.Movimiento
import com.example.inventarioindustrial.model.Solicitud
import com.example.inventarioindustrial.model.TipoMovimiento
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

// Respuesta de cada operación contra el servidor
sealed interface Resultado {
    data object Exito : Resultado
    data object CodigoRepetido : Resultado
    data class Error(val mensaje: String) : Resultado
}

data class ResultadoSolicitud(
    // Materiales que sí quedaron descontados en el servidor
    val confirmados: Set<Int>,
    // null si se confirmó todo
    val error: String?
)

// El repositorio habla con la API (fuente principal) y guarda una copia en Room
class InventarioRepositorio(
    private val baseDatos: InventarioBaseDatos,
    private val api: MaterialesApi
) {

    private val materialDao = baseDatos.materialDao()
    private val movimientoDao = baseDatos.movimientoDao()
    private val solicitudDao = baseDatos.solicitudDao()

    // Evita que dos operaciones modifiquen los datos al mismo tiempo
    private val candado = Mutex()

    // Lista de materiales: se actualiza sola cuando cambia la base de datos
    val materiales: Flow<List<Material>> =
        materialDao.observarTodos().map { lista ->
            lista.map { entidad -> entidad.aMaterial() }
        }

    fun observarMaterial(idMaterial: Int): Flow<Material?> =
        materialDao.observarPorId(idMaterial).map { entidad ->
            entidad?.aMaterial()
        }

    fun observarMovimientos(idMaterial: Int, idUsuario: Int): Flow<List<Movimiento>> =
        movimientoDao.observar(idMaterial, idUsuario).map { lista ->
            lista.map { entidad -> entidad.aMovimiento() }
        }

    fun observarSolicitudes(idUsuario: Int): Flow<List<Solicitud>> =
        solicitudDao.observarDeUsuario(idUsuario).map { lista ->
            lista.map { registro ->
                Solicitud(
                    id = registro.solicitud.id,
                    fecha = registro.solicitud.fecha,
                    lineas = registro.items.map {
                        LineaSolicitud(it.codigo, it.descripcion, it.unidad, it.cantidad)
                    }
                )
            }
        }

    // CONSULTAR (GET): trae los materiales del servidor y actualiza la copia local
    suspend fun sincronizar(): Resultado = protegido {
        guardarCopia(api.consultarTodos())
        Resultado.Exito
    }

    // CREAR (POST)
    suspend fun agregarMaterial(material: Material): Resultado = protegido {
        val codigo = normalizar(material.codigo)
        val remotos = api.consultarTodos()

        if (remotos.any { normalizar(it.codigo) == codigo }) {
            guardarCopia(remotos)
            Resultado.CodigoRepetido
        } else {
            val creado = api.crear(material.aDto(codigo))
            guardarCopia(remotos + creado)

            // La fotografía se queda en el equipo, asociada al material recién creado
            val local = materialDao.listar().firstOrNull { it.remoteId == creado.id }
            if (local != null) {
                materialDao.actualizar(local.copy(fotoRuta = material.fotoRuta))
            }
            Resultado.Exito
        }
    }

    // ACTUALIZAR (PUT)
    suspend fun actualizarMaterial(material: Material): Resultado = protegido {
        val codigo = normalizar(material.codigo)
        val local = materialDao.buscarPorId(material.id)
        val remoteId = local?.remoteId

        if (local == null || remoteId == null) {
            Resultado.Error("El material ya no existe. Actualiza la lista.")
        } else if (api.consultarTodos().any { it.id != remoteId && normalizar(it.codigo) == codigo }) {
            Resultado.CodigoRepetido
        } else {
            val actualizado = api.actualizar(remoteId, material.aDto(codigo))
            materialDao.actualizar(actualizado.aEntidad(local).copy(fotoRuta = material.fotoRuta))

            if (local.fotoRuta != material.fotoRuta) {
                borrarFoto(local.fotoRuta)
            }
            Resultado.Exito
        }
    }

    // ELIMINAR (DELETE): sus movimientos locales se borran junto con él
    suspend fun eliminarMaterial(idMaterial: Int): Resultado = protegido {
        val local = materialDao.buscarPorId(idMaterial)

        if (local != null) {
            val remoteId = local.remoteId
            if (remoteId != null) {
                try {
                    api.eliminar(remoteId)
                } catch (error: HttpException) {
                    // 404: ya lo habían eliminado en el servidor
                    if (error.code() != 404) throw error
                }
            }
            materialDao.eliminar(local)
            borrarFoto(local.fotoRuta)
        }
        Resultado.Exito
    }

    // Llega un nuevo pedido al almacén: sube el stock y queda una ENTRADA en el historial
    suspend fun ingresarStock(idMaterial: Int, cantidad: Int, idUsuario: Int): Resultado = protegido {
        // Se consulta primero el stock actual del servidor
        guardarCopia(api.consultarTodos())
        val local = materialDao.buscarPorId(idMaterial)
        val remoteId = local?.remoteId

        if (cantidad <= 0 || local == null || remoteId == null) {
            Resultado.Error("No se pudo registrar el ingreso. Actualiza la lista.")
        } else {
            val nuevo = local.copy(stock = local.stock + cantidad)
            api.actualizar(remoteId, nuevo.aMaterial().aDto(nuevo.codigo))

            baseDatos.withTransaction {
                materialDao.actualizar(nuevo)
                movimientoDao.insertar(
                    movimiento(idMaterial, TipoMovimiento.ENTRADA, cantidad, idUsuario)
                )
            }
            Resultado.Exito
        }
    }

    // Se confirma la solicitud: baja el stock en el servidor y queda registrada a nombre del usuario
    suspend fun confirmarSolicitud(cantidades: Map<Int, Int>, idUsuario: Int): ResultadoSolicitud {
        val confirmados = mutableSetOf<Int>()

        val resultado = protegido {
            guardarCopia(api.consultarTodos())

            // Primero se revisa que haya stock para todo; si no, no se cambia nada
            val pedidos = mutableListOf<Pair<MaterialEntidad, Int>>()
            var problema: String? = null

            for ((idMaterial, cantidad) in cantidades) {
                val local = materialDao.buscarPorId(idMaterial)
                if (local?.remoteId == null) {
                    problema = "Un material de la solicitud ya no existe."
                } else if (cantidad > local.stock) {
                    problema = "Stock insuficiente de ${local.descripcion}: quedan ${local.stock} ${local.unidad}."
                } else {
                    pedidos.add(local to cantidad)
                }
            }

            val mensaje = problema
            if (mensaje != null) {
                Resultado.Error(mensaje)
            } else {
                var idSolicitud: Int? = null

                for ((local, cantidad) in pedidos) {
                    val nuevo = local.copy(stock = local.stock - cantidad)
                    api.actualizar(checkNotNull(local.remoteId), nuevo.aMaterial().aDto(nuevo.codigo))

                    // Cada material se registra apenas el servidor lo acepta
                    baseDatos.withTransaction {
                        val id = idSolicitud ?: solicitudDao.insertar(
                            SolicitudEntidad(idUsuario = idUsuario, fecha = System.currentTimeMillis())
                        ).toInt()
                        idSolicitud = id

                        materialDao.actualizar(nuevo)
                        solicitudDao.insertarItem(
                            SolicitudItemEntidad(
                                idSolicitud = id,
                                codigo = local.codigo,
                                descripcion = local.descripcion,
                                unidad = local.unidad,
                                cantidad = cantidad
                            )
                        )
                        movimientoDao.insertar(
                            movimiento(local.id, TipoMovimiento.SALIDA, cantidad, idUsuario)
                        )
                    }
                    confirmados.add(local.id)
                }
                Resultado.Exito
            }
        }

        return ResultadoSolicitud(confirmados, (resultado as? Resultado.Error)?.mensaje)
    }

    // Carga los materiales de ejemplo en el servidor (omite los códigos que ya existan)
    suspend fun cargarEjemplos(): Resultado = protegido {
        val existentes = api.consultarTodos().map { normalizar(it.codigo) }.toSet()

        for (ejemplo in materialesIniciales) {
            if (normalizar(ejemplo.codigo) !in existentes) {
                api.crear(ejemplo.aMaterial().aDto(ejemplo.codigo))
            }
        }
        guardarCopia(api.consultarTodos())
        Resultado.Exito
    }

    // Ejecuta una operación y convierte cualquier fallo en un mensaje
    private suspend fun protegido(operacion: suspend () -> Resultado): Resultado {
        return candado.withLock {
            try {
                operacion()
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                Resultado.Error(mensajeDeError(error))
            }
        }
    }

    // Deja la tabla local igual a la del servidor, conservando ids, historial y fotos
    private suspend fun guardarCopia(remotos: List<MaterialDto>) {
        val validos = remotos
            .filter { !it.id.isNullOrBlank() && !it.codigo.isNullOrBlank() }
            .distinctBy { normalizar(it.codigo) }

        val fotosSobrantes = mutableListOf<String?>()

        baseDatos.withTransaction {
            val locales = materialDao.listar()
            val usados = mutableSetOf<Int>()
            val parejas = validos.map { remoto ->
                val local = locales.firstOrNull { it.remoteId == remoto.id && it.id !in usados }
                    // Registros de la versión anterior (sin id remoto): se reconocen por el código
                    ?: locales.firstOrNull {
                        it.remoteId == null && it.codigo == normalizar(remoto.codigo) && it.id !in usados
                    }
                if (local != null) usados.add(local.id)
                remoto to local
            }

            // Lo que ya no está en el servidor se quita
            for (local in locales) {
                if (local.id !in usados) {
                    materialDao.eliminar(local)
                    fotosSobrantes.add(local.fotoRuta)
                }
            }

            // Códigos temporales para que un intercambio de códigos no choque con el índice único
            for ((remoto, local) in parejas) {
                if (local != null && local.codigo != normalizar(remoto.codigo)) {
                    materialDao.actualizar(local.copy(codigo = "tmp-${local.id}"))
                }
            }

            for ((remoto, local) in parejas) {
                if (local == null) {
                    materialDao.insertar(remoto.aEntidad(null))
                } else {
                    materialDao.actualizar(remoto.aEntidad(local))
                }
            }
        }

        fotosSobrantes.forEach { borrarFoto(it) }
    }

    private fun borrarFoto(ruta: String?) {
        if (ruta != null) {
            File(ruta).delete()
        }
    }

    private fun movimiento(idMaterial: Int, tipo: TipoMovimiento, cantidad: Int, idUsuario: Int) =
        MovimientoEntidad(
            idMaterial = idMaterial,
            tipo = tipo.name,
            cantidad = cantidad,
            fecha = System.currentTimeMillis(),
            idUsuario = idUsuario
        )
}

private fun normalizar(codigo: String?): String = codigo.orEmpty().trim().uppercase()

// Conversiones entre la API (Dto), lo que se guarda (Entidad) y lo que usa la pantalla (modelo)
private fun MaterialDto.aEntidad(local: MaterialEntidad?): MaterialEntidad {
    return MaterialEntidad(
        id = local?.id ?: 0,
        codigo = normalizar(codigo),
        descripcion = descripcion.orEmpty(),
        unidad = unidad.orEmpty(),
        precio = precio ?: 0,
        fabricante = fabricante.orEmpty(),
        stock = (stock ?: 0).coerceAtLeast(0),
        categoria = categoria.orEmpty(),
        utilidad = utilidad.orEmpty(),
        claveImagen = claveImagen?.ifBlank { null },
        remoteId = id,
        fotoRuta = local?.fotoRuta
    )
}

private fun Material.aDto(codigoFinal: String): MaterialDto {
    return MaterialDto(
        codigo = codigoFinal,
        descripcion = descripcion,
        unidad = unidad,
        precio = precio,
        fabricante = fabricante,
        stock = stock,
        categoria = categoria,
        utilidad = utilidad,
        claveImagen = claveImagen.orEmpty()
    )
}

private fun MaterialEntidad.aMaterial(): Material {
    return Material(
        id = id,
        codigo = codigo,
        descripcion = descripcion,
        unidad = unidad,
        precio = precio,
        fabricante = fabricante,
        stock = stock,
        categoria = categoria,
        utilidad = utilidad,
        claveImagen = claveImagen,
        fotoRuta = fotoRuta
    )
}

private fun MovimientoEntidad.aMovimiento(): Movimiento {
    val tipoMovimiento = if (tipo == TipoMovimiento.SALIDA.name) {
        TipoMovimiento.SALIDA
    } else {
        TipoMovimiento.ENTRADA
    }

    return Movimiento(
        id = id,
        idMaterial = idMaterial,
        tipo = tipoMovimiento,
        cantidad = cantidad,
        fecha = fecha
    )
}
