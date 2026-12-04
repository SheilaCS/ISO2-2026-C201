package com.sescam.radiodiagnostico.cliente.solicitudes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ValidacionesSolicitudesTest {

    @Test
    void validarIdCorrecto() {
        assertTrue(
                ValidacionesSolicitudes.validarId("5"));
    }

    @Test
    void validarIdCero() {
        assertFalse(
                ValidacionesSolicitudes.validarId("0"));
    }

    @Test
    void validarIdNegativo() {
        assertFalse(
                ValidacionesSolicitudes.validarId("-1"));
    }

    @Test
    void validarIdTexto() {
        assertFalse(
                ValidacionesSolicitudes.validarId("abc"));
    }

    @Test
    void validarIdNull() {
        assertFalse(
                ValidacionesSolicitudes.validarId(null));
    }

    @Test
    void validarTextoCorrecto() {
        assertTrue(
                ValidacionesSolicitudes.validarTexto("RX"));
    }

    @Test
    void validarTextoVacio() {
        assertFalse(
                ValidacionesSolicitudes.validarTexto(""));
    }

    @Test
    void validarTextoNull() {
        assertFalse(
                ValidacionesSolicitudes.validarTexto(null));
    }

    @Test
    void prioridadUrgente() {
        assertTrue(
                ValidacionesSolicitudes.validarPrioridad(
                        "URGENTE"));
    }

    @Test
    void prioridadPreferente() {
        assertTrue(
                ValidacionesSolicitudes.validarPrioridad(
                        "PREFERENTE"));
    }

    @Test
    void prioridadOrdinario() {
        assertTrue(
                ValidacionesSolicitudes.validarPrioridad(
                        "ORDINARIO"));
    }

    @Test
    void prioridadNull() {
        assertFalse(
                ValidacionesSolicitudes.validarPrioridad(
                        null));
    }

    @Test
    void prioridadInvalida() {
        assertFalse(
                ValidacionesSolicitudes.validarPrioridad(
                        "LOQUESEA"));
    }
@Test
void validarTextoEspacios() {
    assertFalse(
            ValidacionesSolicitudes.validarTexto(" "));
}

@Test
void prioridadVacia() {
    assertFalse(
            ValidacionesSolicitudes.validarPrioridad(""));
}
}