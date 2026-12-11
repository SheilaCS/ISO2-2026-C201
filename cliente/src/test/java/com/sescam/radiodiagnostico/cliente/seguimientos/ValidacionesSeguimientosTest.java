package com.sescam.radiodiagnostico.cliente.seguimientos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas de las comprobaciones previas de la pantalla de seguimientos.
 */
@DisplayName("CDU16 · Cliente · ValidacionesSeguimientos")
class ValidacionesSeguimientosTest {

    @Test
    @DisplayName("V1. Credenciales: usuario y contraseña obligatorios")
    void credenciales() {
        assertAll(
                () -> assertTrue(ValidacionesSeguimientos.credencialesCompletas(
                        "medico.demo", "demo".toCharArray())),
                () -> assertFalse(ValidacionesSeguimientos.credencialesCompletas(
                        "", "demo".toCharArray())),
                () -> assertFalse(ValidacionesSeguimientos.credencialesCompletas(
                        "   ", "demo".toCharArray())),
                () -> assertFalse(ValidacionesSeguimientos.credencialesCompletas(
                        null, "demo".toCharArray())),
                () -> assertFalse(ValidacionesSeguimientos.credencialesCompletas(
                        "medico.demo", new char[0])),
                () -> assertFalse(ValidacionesSeguimientos.credencialesCompletas(
                        "medico.demo", null)));
    }

    @Test
    @DisplayName("V2. Texto obligatorio con límite de caracteres (valores límite)")
    void textoObligatorio() {
        assertAll(
                () -> assertTrue(ValidacionesSeguimientos.textoObligatorio("TAC", 100)),
                () -> assertTrue(ValidacionesSeguimientos.textoObligatorio("x".repeat(100), 100)),
                () -> assertTrue(ValidacionesSeguimientos.textoObligatorio(
                        "  " + "x".repeat(100) + "  ", 100)),
                () -> assertFalse(ValidacionesSeguimientos.textoObligatorio("x".repeat(101), 100)),
                () -> assertFalse(ValidacionesSeguimientos.textoObligatorio("", 100)),
                () -> assertFalse(ValidacionesSeguimientos.textoObligatorio("   ", 100)),
                () -> assertFalse(ValidacionesSeguimientos.textoObligatorio(null, 100)));
    }

    @ParameterizedTest(name = "V3. ID válido: \"{0}\"")
    @ValueSource(strings = {"1", " 7 ", "2147483647"})
    void idValido(String id) {
        assertTrue(ValidacionesSeguimientos.idValido(id));
    }

    @ParameterizedTest(name = "V4. ID no válido: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "0", "-1", "abc", "1.5", "2147483648"})
    void idNoValido(String id) {
        assertFalse(ValidacionesSeguimientos.idValido(id));
    }

    @ParameterizedTest(name = "V5. Fecha válida: \"{0}\"")
    @ValueSource(strings = {"2027-01-15", " 2028-02-29 "})
    void fechaValida(String fecha) {
        assertTrue(ValidacionesSeguimientos.fechaValida(fecha));
    }

    @ParameterizedTest(name = "V6. Fecha no válida: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"15/01/2027", "2027-13-01", "2027-02-29", "mañana"})
    void fechaNoValida(String fecha) {
        assertFalse(ValidacionesSeguimientos.fechaValida(fecha));
    }
}
