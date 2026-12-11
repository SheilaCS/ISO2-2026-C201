package com.sescam.radiodiagnostico.cliente.seguimientopaciente;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ValidacionesSeguimientoPacienteTest {

    @Test
    void validarIdPositivo() {

        assertTrue(
                ValidacionesSeguimientoPaciente.validarId(
                        "1"));
    }

    @Test
    void validarIdConEspacios() {

        assertTrue(
                ValidacionesSeguimientoPaciente.validarId(
                        " 10 "));
    }

    @Test
    void validarIdCero() {

        assertFalse(
                ValidacionesSeguimientoPaciente.validarId(
                        "0"));
    }

    @Test
    void validarIdNegativo() {

        assertFalse(
                ValidacionesSeguimientoPaciente.validarId(
                        "-1"));
    }

    @Test
    void validarIdTexto() {

        assertFalse(
                ValidacionesSeguimientoPaciente.validarId(
                        "abc"));
    }

    @Test
    void validarIdNull() {

        assertFalse(
                ValidacionesSeguimientoPaciente.validarId(
                        null));
    }

    @Test
void validarIdVacio() {
    assertFalse(
        ValidacionesSeguimientoPaciente.validarId(""));
}

    @Test
    void validarTextoCorrecto() {

        assertTrue(
                ValidacionesSeguimientoPaciente.validarTexto(
                        "paciente"));
    }

    @Test
    void validarTextoConEspacios() {

        assertTrue(
                ValidacionesSeguimientoPaciente.validarTexto(
                        " paciente "));
    }

    @Test
    void validarTextoVacio() {

        assertFalse(
                ValidacionesSeguimientoPaciente.validarTexto(
                        ""));
    }

    @Test
    void validarTextoEspacios() {

        assertFalse(
                ValidacionesSeguimientoPaciente.validarTexto(
                        "     "));
    }

    @Test
    void validarTextoNull() {

        assertFalse(
                ValidacionesSeguimientoPaciente.validarTexto(
                        null));
    }
}