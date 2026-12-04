package com.example.inventarioindustrial.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Así viaja un material por la API. Todo es opcional porque el servidor podría mandar datos incompletos
data class MaterialDto(
    val id: String? = null,
    val codigo: String? = null,
    val descripcion: String? = null,
    val unidad: String? = null,
    val precio: Int? = null,
    val fabricante: String? = null,
    val stock: Int? = null,
    val categoria: String? = null,
    val utilidad: String? = null,
    val claveImagen: String? = null
)

// API propia (MockAPI): CRUD completo del recurso "materiales"
interface MaterialesApi {

    @GET("materiales")
    suspend fun consultarTodos(): List<MaterialDto>

    @POST("materiales")
    suspend fun crear(@Body material: MaterialDto): MaterialDto

    @PUT("materiales/{id}")
    suspend fun actualizar(@Path("id") id: String, @Body material: MaterialDto): MaterialDto

    @DELETE("materiales/{id}")
    suspend fun eliminar(@Path("id") id: String): MaterialDto
}
