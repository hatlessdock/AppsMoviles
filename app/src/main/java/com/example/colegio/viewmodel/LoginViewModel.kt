package com.example.colegio.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.colegio.data.ReservaRepository
import com.example.colegio.logic.ValidadorUsuario
import com.example.colegio.model.Usuario

class LoginViewModel(private val repository: ReservaRepository) : ViewModel() {
    var nombre by mutableStateOf(""); private set
    var correo by mutableStateOf(""); private set
    var contrasena by mutableStateOf(""); private set
    var isRegister by mutableStateOf(false); private set
    var rol by mutableStateOf(ValidadorUsuario.ROL_DOCENTE); private set
    var error by mutableStateOf<String?>(null); private set

    // Estado del diálogo de recuperación de contraseña
    var mostrarRecuperar by mutableStateOf(false); private set
    var correoRecuperar by mutableStateOf(""); private set
    var nuevaPassRecuperar by mutableStateOf(""); private set
    var confirmarPassRecuperar by mutableStateOf(""); private set
    var errorRecuperar by mutableStateOf<String?>(null); private set

    fun onNombre(v: String) { nombre = v; error = null }
    fun onCorreo(v: String) { correo = v; error = null }
    fun onPass(v: String) { contrasena = v; error = null }
    fun onRol(v: String) { rol = v; error = null }
    fun toggleMode() { isRegister = !isRegister; error = null }

    fun abrirRecuperar() {
        correoRecuperar = correo
        nuevaPassRecuperar = ""
        confirmarPassRecuperar = ""
        errorRecuperar = null
        mostrarRecuperar = true
    }

    fun cerrarRecuperar() {
        mostrarRecuperar = false
        errorRecuperar = null
    }

    fun onCorreoRecuperar(v: String) { correoRecuperar = v; errorRecuperar = null }
    fun onNuevaPassRecuperar(v: String) { nuevaPassRecuperar = v; errorRecuperar = null }
    fun onConfirmarPassRecuperar(v: String) { confirmarPassRecuperar = v; errorRecuperar = null }

    fun login(): Usuario? {
        ValidadorUsuario.validarCorreo(correo)?.let { error = it; return null }
        ValidadorUsuario.validarContrasena(contrasena)?.let { error = it; return null }

        val user = repository.login(correo.trim(), contrasena)
        val errorAcceso = ValidadorUsuario.validarAccesoLogin(user)
        if (errorAcceso != null) {
            error = errorAcceso
            return null
        }
        return user
    }

    fun registrar(): Boolean {
        ValidadorUsuario.validarNombrePerfil(nombre)?.let { error = it; return false }
        val res = repository.registrar(correo.trim(), contrasena, rol, nombre.trim())
        if (res == "OK") {
            error = "Cuenta creada. Espera aprobación del administrador"
            nombre = ""
            contrasena = ""
            isRegister = false
            return true
        }
        error = res
        return false
    }

    fun confirmarRecuperarContrasena(): Boolean {
        ValidadorUsuario.validarCorreo(correoRecuperar)?.let {
            errorRecuperar = it
            return false
        }
        ValidadorUsuario.validarConfirmacionContrasena(nuevaPassRecuperar, confirmarPassRecuperar)?.let {
            errorRecuperar = it
            return false
        }
        val res = repository.recuperarContrasena(correoRecuperar.trim(), nuevaPassRecuperar)
        if (res == "OK") {
            mostrarRecuperar = false
            correo = correoRecuperar.trim().lowercase()
            contrasena = ""
            error = "Contraseña actualizada con éxito. Ya puedes iniciar sesión"
            return true
        }
        errorRecuperar = res
        return false
    }
}