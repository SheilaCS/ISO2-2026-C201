package com.sescam.radiodiagnostico.cliente.seguimientos;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Comprobaciones previas de la pantalla de seguimientos (CDU16, RF07).
 * El servidor repite todas las comprobaciones.
 */
public final class ValidacionesSeguimientos {

    public static final int MAX_TIPO_PRUEBA = 100;
    public static final int MAX_INDICACION = 500;

    private ValidacionesSeguimientos() {
    }

    public static boolean credencialesCompletas(String usuario, char[] clave) {
        return textoObligatorio(usuario, Integer.MAX_VALUE) && clave != null && clave.length > 0;
    }

    /** Texto no vacío y sin superar el máximo de caracteres (sin contar espacios exteriores). */
    public static boolean textoObligatorio(String texto, int maximo) {
        return texto != null && !texto.isBlank() && texto.strip().length() <= maximo;
    }

    /** Entero mayor que 0. */
    public static boolean idValido(String texto) {
        try {
            return texto != null && Integer.parseInt(texto.strip()) > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Fecha con el formato AAAA-MM-DD. */
    public static boolean fechaValida(String texto) {
        if (texto == null) {
            return false;
        }
        try {
            LocalDate.parse(texto.strip());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
