package com.example.inventarioindustrial.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query

// Usuarios de prueba que pueden iniciar sesión
@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["usuario"], unique = true)]
)
data class UsuarioEntidad(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val usuario: String,
    // Clave en texto plano: es un login básico con usuarios de prueba
    val clave: String,
    val nombre: String
)

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios WHERE usuario = :usuario AND clave = :clave LIMIT 1")
    suspend fun validar(usuario: String, clave: String): UsuarioEntidad?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): UsuarioEntidad?
}
