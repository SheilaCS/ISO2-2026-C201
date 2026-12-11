package com.sescam.radiodiagnostico.cliente.informes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ValidacionesInformesTest {

    @Test
    void validarIdCorrecto() {
        assertTrue(
                ValidacionesInformes.validarId("5"));
    }

    @Test
    void validarIdCero() {
        assertFalse(
                ValidacionesInformes.validarId("0"));
    }

    @Test
    void validarIdNegativo() {
        assertFalse(
                ValidacionesInformes.validarId("-1"));
    }

    @Test
    void validarIdTexto() {
        assertFalse(
                ValidacionesInformes.validarId("abc"));
    }

    @Test
    void validarIdNull() {
        assertFalse(
                ValidacionesInformes.validarId(null));
    }

    @Test
    void validarTextoCorrecto() {
        assertTrue(
                ValidacionesInformes.validarTexto("Informe"));
    }

    @Test
    void validarTextoVacio() {
        assertFalse(
                ValidacionesInformes.validarTexto(""));
    }

    @Test
    void validarTextoNull() {
        assertFalse(
                ValidacionesInformes.validarTexto(null));
    }

    @Test
    void imagenesVacias() {
        assertTrue(
                ValidacionesInformes.validarImagenes(""));
    }

    @Test
    void imagenesNull() {
        assertTrue(
                ValidacionesInformes.validarImagenes(null));
    }

    @Test
    void imagenesCorrectas() {
        assertTrue(
                ValidacionesInformes.validarImagenes(
                        "img1,img2,img3"));
    }

    @Test
    void imagenesConHueco() {
        assertFalse(
                ValidacionesInformes.validarImagenes(
                        "img1,,img3"));
    }

    @Test
void validarTextoEspacios() {

    assertFalse(
            ValidacionesInformes.validarTexto(
                    "   "));
}
}