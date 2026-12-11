package com.example.colegio

import com.example.colegio.logic.ValidadorUsuario
import com.example.colegio.model.Usuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidadorUsuarioTest {

    @Test
    fun correoVacioOInvalido_retornaError() {
        assertNotNull(ValidadorUsuario.validarCorreo(""))
        assertNotNull(ValidadorUsuario.validarCorreo("profesor_sin_arroba"))
        assertNotNull(ValidadorUsuario.validarCorreo("profe@sinpunto"))
    }

    @Test
    fun correoInstitucionalValido_noRetornaError() {
        assertNull(ValidadorUsuario.validarCorreo("docente@colegio.cl"))
    }

    @Test
    fun contrasenaCorta_retornaError() {
        assertNotNull(ValidadorUsuario.validarContrasena("123"))
    }

    @Test
    fun confirmacionContrasenaDistinta_retornaError() {
        assertNotNull(ValidadorUsuario.validarConfirmacionContrasena("1234", "5678"))
    }

    @Test
    fun confirmacionContrasenaCoincide_esValida() {
        assertNull(ValidadorUsuario.validarConfirmacionContrasena("clave2026", "clave2026"))
    }

    @Test
    fun nombrePerfilCorto_retornaError() {
        assertNotNull(ValidadorUsuario.validarNombrePerfil("Al"))
    }

    @Test
    fun nombrePerfilValido_noRetornaError() {
        assertNull(ValidadorUsuario.validarNombrePerfil("Sergio Cerda"))
    }

    @Test
    fun todosLosRolesAlRegistrarseRequierenAprobacionDeAdmin() {
        assertTrue(ValidadorUsuario.requiereAprobacionAlRegistrar(ValidadorUsuario.ROL_ADMIN))
        assertTrue(ValidadorUsuario.requiereAprobacionAlRegistrar(ValidadorUsuario.ROL_UTP))
        assertTrue(ValidadorUsuario.requiereAprobacionAlRegistrar(ValidadorUsuario.ROL_DOCENTE))
        assertTrue(ValidadorUsuario.requiereAprobacionAlRegistrar(ValidadorUsuario.ROL_INSPECTOR))
        assertFalse(ValidadorUsuario.requiereAprobacionAlRegistrar("INVITADO"))
    }

    @Test
    fun validarRol_aceptaSoloLos4RolesDefinidos() {
        ValidadorUsuario.ROLES_VALIDOS.forEach { rol ->
            assertNull(ValidadorUsuario.validarRol(rol))
        }
        assertNotNull(ValidadorUsuario.validarRol("OTRO"))
    }

    @Test
    fun loginBloqueaUsuarioInexistenteOPendienteDeAprobacion() {
        assertNotNull(ValidadorUsuario.validarAccesoLogin(null))

        val pendiente = Usuario("nuevo@colegio.cl", "1234", ValidadorUsuario.ROL_DOCENTE, false, "Ana")
        assertNotNull(ValidadorUsuario.validarAccesoLogin(pendiente))

        val aprobado = pendiente.copy(aprobado = true)
        assertNull(ValidadorUsuario.validarAccesoLogin(aprobado))
    }

    @Test
    fun matrizPrivilegiosDiferenciadosPorRol() {
        // ADMIN: control total
        assertTrue(ValidadorUsuario.puedeGestionarUsuarios(ValidadorUsuario.ROL_ADMIN))
        assertTrue(ValidadorUsuario.puedeAprobarReservas(ValidadorUsuario.ROL_ADMIN))
        assertFalse(ValidadorUsuario.esSoloLectura(ValidadorUsuario.ROL_ADMIN))

        // UTP: aprueba reservas pero NO gestiona cuentas de usuarios
        assertFalse(ValidadorUsuario.puedeGestionarUsuarios(ValidadorUsuario.ROL_UTP))
        assertTrue(ValidadorUsuario.puedeAprobarReservas(ValidadorUsuario.ROL_UTP))
        assertFalse(ValidadorUsuario.puedeCrearReservas(ValidadorUsuario.ROL_UTP))

        // DOCENTE: crea reservas pero NO aprueba ni gestiona cuentas
        assertFalse(ValidadorUsuario.puedeGestionarUsuarios(ValidadorUsuario.ROL_DOCENTE))
        assertFalse(ValidadorUsuario.puedeAprobarReservas(ValidadorUsuario.ROL_DOCENTE))
        assertTrue(ValidadorUsuario.puedeCrearReservas(ValidadorUsuario.ROL_DOCENTE))

        // INSPECTOR: solo lectura de matriz de ocupación
        assertFalse(ValidadorUsuario.puedeGestionarUsuarios(ValidadorUsuario.ROL_INSPECTOR))
        assertFalse(ValidadorUsuario.puedeAprobarReservas(ValidadorUsuario.ROL_INSPECTOR))
        assertFalse(ValidadorUsuario.puedeCrearReservas(ValidadorUsuario.ROL_INSPECTOR))
        assertTrue(ValidadorUsuario.esSoloLectura(ValidadorUsuario.ROL_INSPECTOR))
        assertTrue(ValidadorUsuario.puedeVerMatriz(ValidadorUsuario.ROL_INSPECTOR))
    }

    @Test
    fun etiquetasDeRoles_sonLegibles() {
        assertEquals("Administrador", ValidadorUsuario.etiquetaRol(ValidadorUsuario.ROL_ADMIN))
        assertEquals("Jefe UTP", ValidadorUsuario.etiquetaRol(ValidadorUsuario.ROL_UTP))
        assertEquals("Docente", ValidadorUsuario.etiquetaRol(ValidadorUsuario.ROL_DOCENTE))
        assertEquals("Inspector", ValidadorUsuario.etiquetaRol(ValidadorUsuario.ROL_INSPECTOR))
    }
}