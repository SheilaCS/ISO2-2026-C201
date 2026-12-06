package com.sescam.radiodiagnostico.cliente.estadisticasglobales;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidacionesEstadisticasGlobalesTest {

    @Test
    void textoCorrecto() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .textoValido("admin.demo"));
    }

    @Test
    void textoNulo() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .textoValido(null));
    }

    @Test
    void textoVacio() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .textoValido(""));
    }

    @Test
    void textoConEspacios() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .textoValido("   "));
    }

    @Test
    void fechaCorrecta() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .fechaValida("2026-12-06"));
    }

    @Test
    void fechaNula() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida(null));
    }

    @Test
    void fechaVacia() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida(""));
    }

    @Test
    void fechaConEspacios() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida("   "));
    }

    @Test
    void fechaIncorrecta() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida("incorrecta"));
    }

    @Test
    void formatoFechaIncorrecto() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida("06/12/2026"));
    }

    @Test
    void fechaInexistente() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida("2026-02-30"));
    }

    @Test
    void periodoCorrecto() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-01-01",
                                "2026-12-31"));
    }

    @Test
    void periodoIncorrecto() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-12-31",
                                "2026-01-01"));
    }

    @Test
    void periodoFechasIguales() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-12-06",
                                "2026-12-06"));
    }

    @Test
    void periodoFechaInicialIncorrecta() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "incorrecta",
                                "2026-12-31"));
    }

    @Test
    void periodoFechaFinalIncorrecta() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-01-01",
                                "incorrecta"));
    }

    @Test
    void periodoFechaInicialNula() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                null,
                                "2026-12-31"));
    }

    @Test
    void periodoFechaFinalNula() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-01-01",
                                null));
    }
}