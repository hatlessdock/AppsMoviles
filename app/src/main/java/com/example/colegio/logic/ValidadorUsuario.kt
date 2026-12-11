package com.example.colegio.logic

import com.example.colegio.model.Usuario

object ValidadorUsuario {

    const val ROL_ADMIN = "ADMIN"
    const val ROL_UTP = "UTP"
    const val ROL_DOCENTE = "DOCENTE"
    const val ROL_INSPECTOR = "INSPECTOR"

    val ROLES_VALIDOS = listOf(ROL_DOCENTE, ROL_UTP, ROL_INSPECTOR, ROL_ADMIN)

    fun validarCorreo(correo: String): String? {
        val limpio = correo.trim()
        if (limpio.isEmpty()) return "Ingresa tu correo institucional"
        val partes = limpio.split("@")
        if (partes.size != 2 || partes[0].isBlank() || !partes[1].contains(".")) {
            return "Ingresa un correo electrónico válido"
        }
        return null
    }

    fun validarContrasena(pass: String): String? {
        return if (pass.trim().length < 4) {
            "La contraseña debe tener al menos 4 caracteres"
        } else null
    }

    fun validarConfirmacionContrasena(pass: String, confirmacion: String): String? {
        validarContrasena(pass)?.let { return it }
        if (pass != confirmacion) return "Las contraseñas no coinciden"
        return null
    }

    fun validarNombrePerfil(nombre: String): String? {
        return if (nombre.trim().length < 3) {
            "El nombre debe tener al menos 3 caracteres"
        } else null
    }

    fun validarRol(rol: String): String? {
        return if (rol !in ROLES_VALIDOS) "Rol no permitido" else null
    }

    /**
     * Regla de negocio: toda cuenta nueva (sin importar el rol) nace pendiente de aprobación por ADMIN.
     */
    fun requiereAprobacionAlRegistrar(rol: String): Boolean = rol in ROLES_VALIDOS

    fun validarAccesoLogin(usuario: Usuario?): String? {
        if (usuario == null) return "Credenciales incorrectas"
        if (!usuario.aprobado) return "Cuenta pendiente de aprobación por un administrador"
        return null
    }

    // --- Matriz de privilegios por rol ---
    fun puedeGestionarUsuarios(rol: String): Boolean = rol == ROL_ADMIN
    fun puedeAprobarReservas(rol: String): Boolean = rol == ROL_ADMIN || rol == ROL_UTP
    fun puedeCrearReservas(rol: String): Boolean = rol == ROL_DOCENTE
    fun esSoloLectura(rol: String): Boolean = rol == ROL_INSPECTOR
    fun puedeVerMatriz(rol: String): Boolean = rol in ROLES_VALIDOS

    fun etiquetaRol(rol: String): String = when (rol) {
        ROL_ADMIN -> "Administrador"
        ROL_UTP -> "Jefe UTP"
        ROL_DOCENTE -> "Docente"
        ROL_INSPECTOR -> "Inspector"
        else -> rol
    }
}