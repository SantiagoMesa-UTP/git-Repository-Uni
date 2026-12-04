package com.example.inventarioindustrial.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Tabla "materiales": copia local de lo que hay en la API. No puede haber dos con el mismo código
@Entity(
    tableName = "materiales",
    indices = [Index(value = ["codigo"], unique = true)]
)
data class MaterialEntidad(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val codigo: String,

    val descripcion: String,

    val unidad: String,

    val precio: Int,

    val fabricante: String,

    val stock: Int,

    val categoria: String,

    val utilidad: String,

    // Nombre de la imagen incluida en la app (vacío si no tiene)
    val claveImagen: String? = null,

    // Id del material en la API
    val remoteId: String? = null,

    // Ruta de la fotografía tomada con la cámara. Solo existe en este equipo
    val fotoRuta: String? = null
)
