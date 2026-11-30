package com.sescam.radiodiagnostico.cliente.parametros;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class ValidacionesParametrosTest {

    @Test
    @DisplayName("Aceptar texto válido")
    void testTextoValido() {
        assertTrue(
                ValidacionesParametros.validarTexto(
                        "Resonancia"));
    }

    @Test
    @DisplayName("Rechazar texto nulo")
    void testTextoNulo() {
        assertFalse(
                ValidacionesParametros.validarTexto(
                        null));
    }

    @Test
    @DisplayName("Rechazar texto vacío")
    void testTextoVacio() {
        assertFalse(
                ValidacionesParametros.validarTexto(
                        ""));
    }

    @Test
    @DisplayName("Rechazar texto solo espacios")
    void testTextoEspacios() {
        assertFalse(
                ValidacionesParametros.validarTexto(
                        "   "));
    }

    @Test
    @DisplayName("Aceptar categoría TIPO_PRUEBA")
    void testCategoriaTipoPrueba() {

        assertTrue(
                ValidacionesParametros.validarCategoria(
                        "TIPO_PRUEBA"));
    }

    @Test
    @DisplayName("Aceptar categoría PRIORIDAD")
    void testCategoriaPrioridad() {

        assertTrue(
                ValidacionesParametros.validarCategoria(
                        "PRIORIDAD"));
    }

    @Test
    @DisplayName("Aceptar categoría en minúsculas")
    void testCategoriaMinusculas() {

        assertTrue(
                ValidacionesParametros.validarCategoria(
                        "prioridad"));
    }

    @Test
    @DisplayName("Rechazar categoría vacía")
    void testCategoriaVacia() {

        assertFalse(
                ValidacionesParametros.validarCategoria(
                        ""));
    }

    @Test
    @DisplayName("Rechazar categoría nula")
    void testCategoriaNula() {

        assertFalse(
                ValidacionesParametros.validarCategoria(
                        null));
    }

    @Test
    @DisplayName("Rechazar categoría inexistente")
    void testCategoriaIncorrecta() {

        assertFalse(
                ValidacionesParametros.validarCategoria(
                        "XXXX"));
    }
}