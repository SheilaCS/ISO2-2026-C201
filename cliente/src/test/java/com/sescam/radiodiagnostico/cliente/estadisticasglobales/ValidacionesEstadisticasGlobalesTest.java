package com.sescam.radiodiagnostico.cliente.estadisticasglobales;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU21 · Cliente · Validaciones de estadísticas globales")
class ValidacionesEstadisticasGlobalesTest {

    @Test
    @DisplayName("Texto correcto")
    void textoCorrecto() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .textoValido("admin.demo"));
    }

    @Test
    @DisplayName("Texto nulo")
    void textoNulo() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .textoValido(null));
    }

    @Test
    @DisplayName("Texto vacío")
    void textoVacio() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .textoValido(""));
    }

    @Test
    @DisplayName("Texto con espacios")
    void textoConEspacios() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .textoValido("   "));
    }

    @Test
    @DisplayName("Fecha correcta")
    void fechaCorrecta() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .fechaValida("2026-12-06"));
    }

    @Test
    @DisplayName("Fecha nula")
    void fechaNula() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida(null));
    }

    @Test
    @DisplayName("Fecha vacía")
    void fechaVacia() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida(""));
    }

    @Test
    @DisplayName("Fecha con espacios")
    void fechaConEspacios() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida("   "));
    }

    @Test
    @DisplayName("Fecha incorrecta")
    void fechaIncorrecta() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida("incorrecta"));
    }

    @Test
    @DisplayName("Formato de fecha incorrecto")
    void formatoFechaIncorrecto() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida("06/12/2026"));
    }

    @Test
    @DisplayName("Fecha inexistente")
    void fechaInexistente() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .fechaValida("2026-02-30"));
    }

    @Test
    @DisplayName("Periodo correcto")
    void periodoCorrecto() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-01-01",
                                "2026-12-31"));
    }

    @Test
    @DisplayName("Periodo incorrecto")
    void periodoIncorrecto() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-12-31",
                                "2026-01-01"));
    }

    @Test
    @DisplayName("Periodo con fechas iguales")
    void periodoFechasIguales() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-12-06",
                                "2026-12-06"));
    }

    @Test
    @DisplayName("Periodo con fecha inicial incorrecta")
    void periodoFechaInicialIncorrecta() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "incorrecta",
                                "2026-12-31"));
    }

    @Test
    @DisplayName("Periodo con fecha final incorrecta")
    void periodoFechaFinalIncorrecta() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-01-01",
                                "incorrecta"));
    }

    @Test
    @DisplayName("Periodo con fecha inicial nula")
    void periodoFechaInicialNula() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                null,
                                "2026-12-31"));
    }

    @Test
    @DisplayName("Periodo con fecha final nula")
    void periodoFechaFinalNula() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-01-01",
                                null));
    }

    // Nuevos casos de prueba de valores límite.

    @Test
    @DisplayName("Fecha bisiesta válida como valor límite")
    void fechaBisiestaValida() {

        assertTrue(
                ValidacionesEstadisticasGlobales
                        .fechaValida("2028-02-29"));
    }

    @Test
    @DisplayName("Periodo invertido por un solo día")
    void periodoInvertidoUnDia() {

        assertFalse(
                ValidacionesEstadisticasGlobales
                        .periodoValido(
                                "2026-12-07",
                                "2026-12-06"));
    }
}