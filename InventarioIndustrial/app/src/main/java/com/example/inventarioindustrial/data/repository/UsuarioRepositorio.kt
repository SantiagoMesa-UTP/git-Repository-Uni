package com.example.inventarioindustrial.data.repository

import com.example.inventarioindustrial.data.local.UsuarioDao
import com.example.inventarioindustrial.data.local.UsuarioEntidad
import com.example.inventarioindustrial.data.session.SesionPreferencias
import com.example.inventarioindustrial.model.Usuario

class UsuarioRepositorio(
    private val dao: UsuarioDao,
    private val sesion: SesionPreferencias
) {
    suspend fun usuarioConSesion(): Usuario? {
        val id = sesion.idUsuario() ?: return null
        return dao.buscarPorId(id)?.aUsuario()
    }

    // Devuelve null si el usuario o la clave no son correctos
    suspend fun iniciarSesion(usuario: String, clave: String): Usuario? {
        val encontrado = dao.validar(usuario.trim().lowercase(), clave) ?: return null
        sesion.guardar(encontrado.id)
        return encontrado.aUsuario()
    }

    fun cerrarSesion() {
        sesion.cerrar()
    }

    private fun UsuarioEntidad.aUsuario() = Usuario(id, usuario, nombre)
}
