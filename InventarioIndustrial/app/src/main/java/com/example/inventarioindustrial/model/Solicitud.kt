package com.example.inventarioindustrial.model

// Pedido confirmado por un usuario
data class Solicitud(
    val id: Int,
    val fecha: Long,
    val lineas: List<LineaSolicitud>
)

data class LineaSolicitud(
    val codigo: String,
    val descripcion: String,
    val unidad: String,
    val cantidad: Int
)

data class Usuario(
    val id: Int,
    val usuario: String,
    val nombre: String
)
