package com.example.colegio.data.remote

import retrofit2.Response
import retrofit2.http.*

data class UsuarioDto(
    val correo: String,
    val contrasena: String,
    val rol: String,
    val aprobado: Boolean,
    val nombre: String? = ""
)

data class RecuperarContrasenaRequest(
    val nuevaContrasena: String
)

data class ActualizarPerfilRequest(
    val nombre: String,
    val contrasena: String? = null
)

data class SolicitudDto(
    val id: Int? = null,
    val nombreUsuario: String,
    val motivoUso: String,
    val puestoId: Int,
    val moduloId: Int,
    val requiereFlexibilidad: Boolean,
    val motivoFlexibilidad: String,
    val tieneFotoAdjunta: Boolean,
    val estado: String,
    val fechaReserva: String,
    val esPrioritaria: Boolean,
    val documentoAdjunto: String
)

interface ColegioApiService {
    @GET("api/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body usuario: UsuarioDto): UsuarioDto

    @PUT("api/usuarios/{correo}/aprobar")
    suspend fun aprobarAdmin(@Path("correo") correo: String): UsuarioDto

    @PUT("api/usuarios/{correo}/recuperar-contrasena")
    suspend fun recuperarContrasena(
        @Path("correo") correo: String,
        @Body body: RecuperarContrasenaRequest
    ): Response<UsuarioDto>

    @PUT("api/usuarios/{correo}/perfil")
    suspend fun actualizarPerfil(
        @Path("correo") correo: String,
        @Body body: ActualizarPerfilRequest
    ): Response<UsuarioDto>

    @DELETE("api/usuarios/{correo}")
    suspend fun eliminarUsuario(@Path("correo") correo: String): Response<Unit>

    @GET("api/solicitudes")
    suspend fun listarSolicitudes(): List<SolicitudDto>

    @POST("api/solicitudes")
    suspend fun crearSolicitud(@Body solicitud: SolicitudDto): SolicitudDto

    @PUT("api/solicitudes/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") id: Int,
        @Query("estado") estado: String
    ): SolicitudDto

    @DELETE("api/solicitudes/{id}")
    suspend fun eliminarSolicitud(@Path("id") id: Int): Response<Unit>
}