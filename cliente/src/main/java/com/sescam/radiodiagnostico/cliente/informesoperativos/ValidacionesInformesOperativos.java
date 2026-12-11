package com.sescam.radiodiagnostico.cliente.informesoperativos;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Validaciones del cliente de informes operativos (CDU20, RF16).
 */
public class ValidacionesInformesOperativos {

    /** Duración máxima del periodo, la misma que admite el servidor. */
    public static final int MAXIMO_DIAS = 366;
    /** Número máximo de médicos, el mismo que admite el servidor. */
    public static final int MAXIMO_MEDICOS = 20;

    private ValidacionesInformesOperativos() {
    }

    public static boolean validarTexto(String texto) {
        return texto != null && !texto.trim().isEmpty();
    }

    /** Fecha con formato AAAA-MM-DD. */
    public static boolean validarFecha(String texto) {
        try {
            LocalDate.parse(texto.trim());
            return true;
        } catch (DateTimeParseException | NullPointerException e) {
            return false;
        }
    }

    /** Dos fechas válidas, la final no anterior a la inicial y como máximo un año. */
    public static boolean validarPeriodo(String desde, String hasta) {
        if (!validarFecha(desde) || !validarFecha(hasta)) {
            return false;
        }
        LocalDate inicio = LocalDate.parse(desde.trim());
        LocalDate fin = LocalDate.parse(hasta.trim());
        return !fin.isBefore(inicio) && ChronoUnit.DAYS.between(inicio, fin) + 1 <= MAXIMO_DIAS;
    }

    /** Lista de ID de médico positivos separados por comas, por ejemplo "1,2,3". */
    public static boolean validarMedicos(String texto) {
        if (!validarTexto(texto)) {
            return false;
        }
        String[] partes = texto.split(",");
        if (partes.length > MAXIMO_MEDICOS) {
            return false;
        }
        for (String parte : partes) {
            try {
                if (Integer.parseInt(parte.trim()) <= 0) {
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }
}
