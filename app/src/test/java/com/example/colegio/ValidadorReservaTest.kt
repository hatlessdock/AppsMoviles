package com.example.colegio

import com.example.colegio.logic.ValidadorReserva
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ValidadorReservaTest {

    @Test
    fun nombreMenorA3Caracteres_retornaError() {
        assertNotNull(ValidadorReserva.validarNombre("Jo"))
    }

    @Test
    fun nombreValido_noRetornaError() {
        assertNull(ValidadorReserva.validarNombre("Prof. Carlos Soto"))
    }

    @Test
    fun motivoMenorA5Caracteres_retornaError() {
        assertNotNull(ValidadorReserva.validarMotivo("8vo"))
    }

    @Test
    fun motivoValido_noRetornaError() {
        assertNull(ValidadorReserva.validarMotivo("8vo Básico - Ciencias"))
    }

    @Test
    fun reservaNoPrioritaria_noExigeRespaldo() {
        assertNull(
            ValidadorReserva.validarRespaldoUrgencia(
                esPrioritaria = false,
                motivoUrgencia = "",
                tieneFoto = false,
                documentoAdjunto = ""
            )
        )
    }

    @Test
    fun reservaPrioritariaSinMotivoSuficiente_retornaError() {
        assertNotNull(
            ValidadorReserva.validarRespaldoUrgencia(
                esPrioritaria = true,
                motivoUrgencia = "Hoy",
                tieneFoto = true,
                documentoAdjunto = ""
            )
        )
    }

    @Test
    fun reservaPrioritariaSinFotoNiDocumento_retornaError() {
        assertNotNull(
            ValidadorReserva.validarRespaldoUrgencia(
                esPrioritaria = true,
                motivoUrgencia = "Filtración de agua en sala",
                tieneFoto = false,
                documentoAdjunto = ""
            )
        )
    }

    @Test
    fun reservaPrioritariaConFoto_esValida() {
        assertNull(
            ValidadorReserva.validarRespaldoUrgencia(
                esPrioritaria = true,
                motivoUrgencia = "Filtración de agua en sala",
                tieneFoto = true,
                documentoAdjunto = ""
            )
        )
    }

    @Test
    fun reservaPrioritariaConDocumento_esValida() {
        assertNull(
            ValidadorReserva.validarRespaldoUrgencia(
                esPrioritaria = true,
                motivoUrgencia = "Filtración de agua en sala",
                tieneFoto = false,
                documentoAdjunto = "autorizacion_utp.pdf"
            )
        )
    }

    @Test
    fun fechaFeriadoLegal_esRechazadaComoDiaHabil() {
        val feriados = setOf("2026-09-18", "2026-09-19")
        assertFalse(ValidadorReserva.esDiaHabil(Calendar.FRIDAY, "2026-09-18", feriados))
    }

    @Test
    fun fechaFinDeSemana_esRechazadaComoDiaHabil() {
        assertFalse(ValidadorReserva.esDiaHabil(Calendar.SATURDAY, "2026-11-28", emptySet()))
        assertFalse(ValidadorReserva.esDiaHabil(Calendar.SUNDAY, "2026-11-29", emptySet()))
    }

    @Test
    fun fechaLaboralSinFeriado_esDiaHabil() {
        assertTrue(ValidadorReserva.esDiaHabil(Calendar.TUESDAY, "2026-11-24", setOf("2026-09-18")))
    }

    @Test
    fun mismoPuestoModuloYFechaAprobada_detectaChoque() {
        val aprobadas = listOf(Triple(1, 2, "2026-11-25"))
        assertTrue(ValidadorReserva.hayChoqueHorario(1, 2, "2026-11-25", aprobadas))
    }

    @Test
    fun distintoModuloEnMismoPuesto_noDetectaChoque() {
        val aprobadas = listOf(Triple(1, 2, "2026-11-25"))
        assertFalse(ValidadorReserva.hayChoqueHorario(1, 3, "2026-11-25", aprobadas))
    }
}