package com.example.colegio.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.colegio.data.remote.ActualizarPerfilRequest
import com.example.colegio.data.remote.RecuperarContrasenaRequest
import com.example.colegio.data.remote.RetrofitClient
import com.example.colegio.data.remote.SolicitudDto
import com.example.colegio.data.remote.UsuarioDto
import com.example.colegio.logic.ValidadorUsuario
import com.example.colegio.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.util.Calendar

class ReservaRepository(private val context: Context) {

    private val scopeRed = CoroutineScope(Dispatchers.IO)

    init {
        ColegioCacheLocal.inicializarDatos(context)
        sincronizarTodo()
    }

    private suspend fun marcarOnline() {
        withContext(Dispatchers.Main) {
            ColegioCacheLocal.modoOffline = false
            ColegioCacheLocal.mensajeConexion = null
        }
    }

    private suspend fun manejarErrorRed(tag: String, accionLocal: String, e: Exception) {
        val mensajeUsuario = when (e) {
            is IOException -> "Sin conexión a internet. $accionLocal en SQLite."
            is HttpException -> "Servidor no disponible (HTTP ${e.code()}). $accionLocal en SQLite."
            else -> "Error inesperado de red. $accionLocal en SQLite."
        }
        Log.w(tag, "$mensajeUsuario (${e.message})")
        withContext(Dispatchers.Main) {
            ColegioCacheLocal.modoOffline = true
            ColegioCacheLocal.mensajeConexion = mensajeUsuario
        }
    }

    fun sincronizarTodo() {
        scopeRed.launch {
            // Año actual y siguiente: la lista de fechas disponibles puede cruzar el fin de año
            val anioActual = Calendar.getInstance().get(Calendar.YEAR)
            val feriados = mutableSetOf<String>()
            for (anio in anioActual..anioActual + 1) {
                try {
                    feriados += RetrofitClient.feriadosApi.obtenerFeriadosChile(anio).map { it.date }
                } catch (e: Exception) {
                    Log.w("API_EXTERNA", "No se pudieron cargar los feriados de $anio: ${e.message}")
                }
            }
            if (feriados.isNotEmpty()) {
                ColegioCacheLocal.feriadosChile = feriados
                Log.d("API_EXTERNA", "Feriados cargados: ${feriados.size}")
            }

            var huboErrorBackend = false

            try {
                val remotos = RetrofitClient.colegioApi.listarUsuarios()
                if (remotos.isNotEmpty()) {
                    val lista = remotos.map {
                        Usuario(it.correo, it.contrasena, it.rol, it.aprobado, it.nombre.orEmpty())
                    }
                    withContext(Dispatchers.Main) {
                        ColegioCacheLocal.usuarios.clear()
                        ColegioCacheLocal.usuarios.addAll(lista)
                    }
                    ColegioCacheLocal.guardarUsuarios(context)
                } else {
                    ColegioCacheLocal.usuarios.toList().forEach { u ->
                        RetrofitClient.colegioApi.crearUsuario(
                            UsuarioDto(u.correo, u.contrasena, u.rol, u.aprobado, u.nombre)
                        )
                    }
                }
            } catch (e: Exception) {
                huboErrorBackend = true
                manejarErrorRed("API_SPRING", "Trabajando con usuarios locales", e)
            }

            try {
                val remotas = RetrofitClient.colegioApi.listarSolicitudes()
                if (remotas.isNotEmpty()) {
                    val lista = remotas.map { dto ->
                        SolicitudReserva(
                            id = dto.id ?: ColegioCacheLocal.generarId(),
                            nombreUsuario = dto.nombreUsuario,
                            motivoUso = dto.motivoUso,
                            puesto = ColegioCacheLocal.listaPuestos.find { it.id == dto.puestoId }
                                ?: ColegioCacheLocal.listaPuestos[0],
                            modulo = ColegioCacheLocal.listaModulos.find { it.id == dto.moduloId }
                                ?: ColegioCacheLocal.listaModulos[0],
                            requiereFlexibilidad = dto.requiereFlexibilidad,
                            motivoFlexibilidad = dto.motivoFlexibilidad,
                            tieneFotoAdjunta = dto.tieneFotoAdjunta,
                            estado = runCatching { EstadoSolicitud.valueOf(dto.estado) }
                                .getOrDefault(EstadoSolicitud.PENDIENTE),
                            fechaReserva = dto.fechaReserva,
                            esPrioritaria = dto.esPrioritaria,
                            documentoAdjunto = dto.documentoAdjunto
                        )
                    }
                    withContext(Dispatchers.Main) {
                        ColegioCacheLocal.solicitudes.clear()
                        ColegioCacheLocal.solicitudes.addAll(lista)
                    }
                    ColegioCacheLocal.guardar(context)
                }
            } catch (e: Exception) {
                huboErrorBackend = true
                manejarErrorRed("API_SPRING", "Mostrando reservas locales", e)
            }

            if (!huboErrorBackend) {
                marcarOnline()
            }
        }
    }

    fun obtenerUsuario(correo: String): Usuario? =
        ColegioCacheLocal.usuarios.find { it.correo.equals(correo.trim(), ignoreCase = true) }

    fun login(correo: String, pass: String): Usuario? =
        ColegioCacheLocal.usuarios.find {
            it.correo.equals(correo.trim(), ignoreCase = true) && it.contrasena == pass
        }

    fun registrar(correo: String, pass: String, rol: String, nombre: String = ""): String {
        val correoLimpio = correo.trim().lowercase()
        ValidadorUsuario.validarCorreo(correoLimpio)?.let { return it }
        ValidadorUsuario.validarContrasena(pass)?.let { return it }
        ValidadorUsuario.validarRol(rol)?.let { return it }
        if (nombre.isNotBlank()) {
            ValidadorUsuario.validarNombrePerfil(nombre)?.let { return it }
        }
        if (ColegioCacheLocal.usuarios.any { it.correo.equals(correoLimpio, ignoreCase = true) }) {
            return "El correo ya está registrado"
        }

        val aprobadoInicial = !ValidadorUsuario.requiereAprobacionAlRegistrar(rol)
        val nuevo = Usuario(correoLimpio, pass.trim(), rol, aprobadoInicial, nombre.trim())
        ColegioCacheLocal.usuarios.add(nuevo)
        ColegioCacheLocal.guardarUsuarios(context)

        scopeRed.launch {
            try {
                RetrofitClient.colegioApi.crearUsuario(
                    UsuarioDto(nuevo.correo, nuevo.contrasena, nuevo.rol, nuevo.aprobado, nuevo.nombre)
                )
                marcarOnline()
            } catch (e: Exception) {
                manejarErrorRed("API_SPRING", "Registro respaldado", e)
            }
        }
        return "OK"
    }

    fun recuperarContrasena(correo: String, nuevaPass: String): String {
        val correoLimpio = correo.trim().lowercase()
        ValidadorUsuario.validarCorreo(correoLimpio)?.let { return it }
        ValidadorUsuario.validarContrasena(nuevaPass)?.let { return it }

        val idx = ColegioCacheLocal.usuarios.indexOfFirst {
            it.correo.equals(correoLimpio, ignoreCase = true)
        }
        if (idx == -1) return "No existe una cuenta registrada con ese correo"

        val actual = ColegioCacheLocal.usuarios[idx]
        ColegioCacheLocal.usuarios[idx] = actual.copy(contrasena = nuevaPass.trim())
        ColegioCacheLocal.guardarUsuarios(context)

        scopeRed.launch {
            try {
                RetrofitClient.colegioApi.recuperarContrasena(
                    actual.correo,
                    RecuperarContrasenaRequest(nuevaPass.trim())
                )
                marcarOnline()
            } catch (e: Exception) {
                manejarErrorRed("API_SPRING", "Cambio de clave guardado", e)
            }
        }
        return "OK"
    }

    fun actualizarPerfil(correo: String, nuevoNombre: String, nuevaPass: String?): String {
        ValidadorUsuario.validarNombrePerfil(nuevoNombre)?.let { return it }
        val passLimpia = nuevaPass?.trim().orEmpty()
        if (passLimpia.isNotEmpty()) {
            ValidadorUsuario.validarContrasena(passLimpia)?.let { return it }
        }

        val idx = ColegioCacheLocal.usuarios.indexOfFirst {
            it.correo.equals(correo.trim(), ignoreCase = true)
        }
        if (idx == -1) return "Usuario no encontrado"

        val actual = ColegioCacheLocal.usuarios[idx]
        val actualizado = actual.copy(
            nombre = nuevoNombre.trim(),
            contrasena = if (passLimpia.isNotEmpty()) passLimpia else actual.contrasena
        )
        ColegioCacheLocal.usuarios[idx] = actualizado
        ColegioCacheLocal.guardarUsuarios(context)

        scopeRed.launch {
            try {
                RetrofitClient.colegioApi.actualizarPerfil(
                    actual.correo,
                    ActualizarPerfilRequest(
                        nombre = actualizado.nombre,
                        contrasena = passLimpia.ifEmpty { null }
                    )
                )
                marcarOnline()
            } catch (e: Exception) {
                manejarErrorRed("API_SPRING", "Perfil guardado", e)
            }
        }
        return "OK"
    }

    fun getUsuariosPendientes() = ColegioCacheLocal.usuarios.filter { !it.aprobado }

    fun aprobarUsuario(correo: String) {
        val i = ColegioCacheLocal.usuarios.indexOfFirst { it.correo == correo }
        if (i != -1) {
            ColegioCacheLocal.usuarios[i] = ColegioCacheLocal.usuarios[i].copy(aprobado = true)
            ColegioCacheLocal.guardarUsuarios(context)

            scopeRed.launch {
                try {
                    RetrofitClient.colegioApi.aprobarAdmin(correo)
                    marcarOnline()
                } catch (e: Exception) {
                    manejarErrorRed("API_SPRING", "Aprobación guardada", e)
                }
            }
        }
    }

    fun rechazarUsuario(correo: String) {
        val i = ColegioCacheLocal.usuarios.indexOfFirst { it.correo == correo }
        if (i != -1) {
            ColegioCacheLocal.usuarios.removeAt(i)
            ColegioCacheLocal.guardarUsuarios(context)

            scopeRed.launch {
                try {
                    RetrofitClient.colegioApi.eliminarUsuario(correo)
                    marcarOnline()
                } catch (e: Exception) {
                    manejarErrorRed("API_SPRING", "Denegación guardada", e)
                }
            }
        }
    }

    fun obtenerPuestos() = ColegioCacheLocal.listaPuestos
    fun obtenerModulos() = ColegioCacheLocal.listaModulos
    fun obtenerSolicitudes() = ColegioCacheLocal.solicitudes
    fun obtenerFoto(id: Int): Bitmap? = ColegioCacheLocal.fotosCapturadas[id]
    fun obtenerFechasPosibles(esPrioritaria: Boolean) = ColegioCacheLocal.obtenerFechasPosibles(esPrioritaria)

    fun estadoPuesto(puestoId: Int, moduloId: Int, fecha: String = ""): EstadoPuesto {
        val hoyIso = ColegioCacheLocal.obtenerFechaHoyIso()
        val fechaConsulta = if (fecha.isBlank()) hoyIso else fecha

        if (fechaConsulta < hoyIso) {
            return EstadoPuesto.Disponible
        }

        val aprobada = ColegioCacheLocal.solicitudes.find {
            it.puesto.id == puestoId &&
                    it.modulo.id == moduloId &&
                    it.estado == EstadoSolicitud.APROBADA &&
                    it.fechaReserva == fechaConsulta
        }
        return if (aprobada != null) {
            EstadoPuesto.EnUso(aprobada.nombreUsuario, aprobada.motivoUso, aprobada.motivoFlexibilidad)
        } else {
            EstadoPuesto.Disponible
        }
    }

    fun crearSolicitud(
        nombre: String,
        motivo: String,
        puesto: Puesto,
        modulo: ModuloHorario,
        fecha: String,
        reqFlex: Boolean,
        motFlex: String,
        esPrioritaria: Boolean,
        foto: Bitmap?,
        documento: String
    ): Boolean {
        if (estadoPuesto(puesto.id, modulo.id, fecha) is EstadoPuesto.EnUso) return false
        val idLocal = ColegioCacheLocal.generarId()
        if (foto != null) ColegioCacheLocal.fotosCapturadas[idLocal] = foto

        val nueva = SolicitudReserva(
            id = idLocal,
            nombreUsuario = nombre,
            motivoUso = motivo,
            puesto = puesto,
            modulo = modulo,
            requiereFlexibilidad = reqFlex,
            motivoFlexibilidad = motFlex,
            tieneFotoAdjunta = foto != null,
            estado = EstadoSolicitud.PENDIENTE,
            fechaReserva = fecha,
            esPrioritaria = esPrioritaria,
            documentoAdjunto = documento
        )
        ColegioCacheLocal.solicitudes.add(nueva)
        ColegioCacheLocal.guardar(context)

        scopeRed.launch {
            try {
                val guardadaRemota = RetrofitClient.colegioApi.crearSolicitud(
                    SolicitudDto(
                        id = null,
                        nombreUsuario = nueva.nombreUsuario,
                        motivoUso = nueva.motivoUso,
                        puestoId = nueva.puesto.id,
                        moduloId = nueva.modulo.id,
                        requiereFlexibilidad = nueva.requiereFlexibilidad,
                        motivoFlexibilidad = nueva.motivoFlexibilidad,
                        tieneFotoAdjunta = nueva.tieneFotoAdjunta,
                        estado = nueva.estado.name,
                        fechaReserva = nueva.fechaReserva,
                        esPrioritaria = nueva.esPrioritaria,
                        documentoAdjunto = nueva.documentoAdjunto
                    )
                )
                val idRemoto = guardadaRemota.id
                if (idRemoto != null && idRemoto != idLocal) {
                    withContext(Dispatchers.Main) {
                        val idx = ColegioCacheLocal.solicitudes.indexOfFirst { it.id == idLocal }
                        if (idx != -1) {
                            ColegioCacheLocal.solicitudes[idx] =
                                ColegioCacheLocal.solicitudes[idx].copy(id = idRemoto)
                        }
                        if (foto != null) {
                            ColegioCacheLocal.fotosCapturadas.remove(idLocal)
                            ColegioCacheLocal.fotosCapturadas[idRemoto] = foto
                        }
                    }
                    ColegioCacheLocal.guardar(context)
                }
                marcarOnline()
            } catch (e: Exception) {
                manejarErrorRed("API_SPRING", "Reserva guardada", e)
            }
        }
        return true
    }

    fun aprobarSolicitud(id: Int) {
        val i = ColegioCacheLocal.solicitudes.indexOfFirst { it.id == id }
        if (i != -1) {
            val sol = ColegioCacheLocal.solicitudes[i]
            ColegioCacheLocal.solicitudes[i] = sol.copy(estado = EstadoSolicitud.APROBADA)
            for (j in ColegioCacheLocal.solicitudes.indices) {
                val s = ColegioCacheLocal.solicitudes[j]
                if (s.id != id && s.puesto.id == sol.puesto.id && s.modulo.id == sol.modulo.id && s.fechaReserva == sol.fechaReserva && s.estado == EstadoSolicitud.PENDIENTE) {
                    ColegioCacheLocal.solicitudes[j] = s.copy(estado = EstadoSolicitud.RECHAZADA)
                }
            }
            ColegioCacheLocal.guardar(context)

            scopeRed.launch {
                try {
                    RetrofitClient.colegioApi.cambiarEstado(id, "APROBADA")
                    marcarOnline()
                } catch (e: Exception) {
                    manejarErrorRed("API_SPRING", "Aprobación guardada", e)
                }
            }
        }
    }

    fun rechazarSolicitud(id: Int) {
        val i = ColegioCacheLocal.solicitudes.indexOfFirst { it.id == id }
        if (i != -1) {
            ColegioCacheLocal.solicitudes[i] = ColegioCacheLocal.solicitudes[i].copy(estado = EstadoSolicitud.RECHAZADA)
            ColegioCacheLocal.guardar(context)

            scopeRed.launch {
                try {
                    RetrofitClient.colegioApi.cambiarEstado(id, "RECHAZADA")
                    marcarOnline()
                } catch (e: Exception) {
                    manejarErrorRed("API_SPRING", "Rechazo guardado", e)
                }
            }
        }
    }

    fun eliminarSolicitud(id: Int) {
        val i = ColegioCacheLocal.solicitudes.indexOfFirst { it.id == id }
        if (i != -1) {
            ColegioCacheLocal.solicitudes.removeAt(i)
            ColegioCacheLocal.fotosCapturadas.remove(id)
            ColegioCacheLocal.guardar(context)

            scopeRed.launch {
                try {
                    RetrofitClient.colegioApi.eliminarSolicitud(id)
                    marcarOnline()
                } catch (e: Exception) {
                    manejarErrorRed("API_SPRING", "Eliminación guardada", e)
                }
            }
        }
    }
}