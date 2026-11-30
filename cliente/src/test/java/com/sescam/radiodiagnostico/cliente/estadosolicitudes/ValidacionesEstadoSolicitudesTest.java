package com.sescam.radiodiagnostico.cliente.estadosolicitudes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ValidacionesEstadoSolicitudesTest {

    @Test
    void validarIdPositivo() {

        assertTrue(
                ValidacionesEstadoSolicitudes.validarId(
                        "1"));
    }

    @Test
    void validarIdConEspacios() {

        assertTrue(
                ValidacionesEstadoSolicitudes.validarId(
                        " 10 "));
    }

    @Test
    void validarIdCero() {

        assertFalse(
                ValidacionesEstadoSolicitudes.validarId(
                        "0"));
    }

    @Test
    void validarIdNegativo() {

        assertFalse(
                ValidacionesEstadoSolicitudes.validarId(
                        "-1"));
    }

    @Test
    void validarIdTexto() {

        assertFalse(
                ValidacionesEstadoSolicitudes.validarId(
                        "abc"));
    }

    @Test
    void validarIdNull() {

        assertFalse(
                ValidacionesEstadoSolicitudes.validarId(
                        null));
    }

    @Test
    void validarTextoCorrecto() {

        assertTrue(
                ValidacionesEstadoSolicitudes.validarTexto(
                        "medico"));
    }

    @Test
    void validarTextoConEspacios() {

        assertTrue(
                ValidacionesEstadoSolicitudes.validarTexto(
                        " demo "));
    }

    @Test
    void validarTextoVacio() {

        assertFalse(
                ValidacionesEstadoSolicitudes.validarTexto(
                        ""));
    }

    @Test
    void validarTextoEspacios() {

        assertFalse(
                ValidacionesEstadoSolicitudes.validarTexto(
                        "    "));
    }

    @Test
    void validarTextoNull() {

        assertFalse(
                ValidacionesEstadoSolicitudes.validarTexto(
                        null));
    }
}