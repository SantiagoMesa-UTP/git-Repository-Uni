package com.example.inventarioindustrial.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

// Un pedido confirmado: pertenece a un usuario
@Entity(
    tableName = "solicitudes",
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntidad::class,
            parentColumns = ["id"],
            childColumns = ["idUsuario"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["idUsuario"])]
)
data class SolicitudEntidad(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val idUsuario: Int,
    val fecha: Long
)

// Cada material de un pedido. Se copian sus datos para que el historial
// no cambie si después se edita o se elimina el material
@Entity(
    tableName = "solicitud_items",
    foreignKeys = [
        ForeignKey(
            entity = SolicitudEntidad::class,
            parentColumns = ["id"],
            childColumns = ["idSolicitud"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["idSolicitud"])]
)
data class SolicitudItemEntidad(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val idSolicitud: Int,
    val codigo: String,
    val descripcion: String,
    val unidad: String,
    val cantidad: Int
)

data class SolicitudConItems(
    @Embedded val solicitud: SolicitudEntidad,
    @Relation(parentColumn = "id", entityColumn = "idSolicitud")
    val items: List<SolicitudItemEntidad>
)

@Dao
interface SolicitudDao {
    // Solo las solicitudes del usuario indicado
    @Transaction
    @Query("SELECT * FROM solicitudes WHERE idUsuario = :idUsuario ORDER BY fecha DESC, id DESC")
    fun observarDeUsuario(idUsuario: Int): Flow<List<SolicitudConItems>>

    @Insert
    suspend fun insertar(solicitud: SolicitudEntidad): Long

    @Insert
    suspend fun insertarItem(item: SolicitudItemEntidad)
}
