package com.sescam.radiodiagnostico.cliente.estadisticas;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Validaciones del cliente de estadísticas del médico (CDU19, RF11).
 */
public class ValidacionesEstadisticas {

    private ValidacionesEstadisticas() {
    }

    public static boolean validarTexto(String texto) {
        return texto != null && !texto.trim().isEmpty();
    }

    /** Una fecha vacía es válida (sin límite); si no, debe ser AAAA-MM-DD y existir. */
    public static boolean validarFecha(String texto) {
        if (!validarTexto(texto)) {
            return true;
        }
        try {
            LocalDate.parse(texto.trim());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /** Si hay dos fechas válidas, la inicial no puede ser posterior a la final. */
    public static boolean validarPeriodo(String desde, String hasta) {
        if (!validarFecha(desde) || !validarFecha(hasta)) {
            return false;
        }
        if (!validarTexto(desde) || !validarTexto(hasta)) {
            return true;
        }
        return !LocalDate.parse(desde.trim()).isAfter(LocalDate.parse(hasta.trim()));
    }
}