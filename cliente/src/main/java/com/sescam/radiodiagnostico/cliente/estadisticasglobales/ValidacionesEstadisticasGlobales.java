package com.sescam.radiodiagnostico.cliente.estadisticasglobales;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class ValidacionesEstadisticasGlobales {

    public static boolean textoValido(String texto) {

        return texto != null && !texto.isBlank();
    }

    public static boolean fechaValida(String fecha) {

        if (!textoValido(fecha)) {
            return false;
        }

        try {

            LocalDate.parse(fecha);
            return true;

        } catch (DateTimeParseException e) {

            return false;
        }
    }

    public static boolean periodoValido(
            String desde, String hasta) {

        if (!fechaValida(desde)
                || !fechaValida(hasta)) {

            return false;
        }

        LocalDate inicial = LocalDate.parse(desde);
        LocalDate finalPeriodo = LocalDate.parse(hasta);

        return !inicial.isAfter(finalPeriodo);
    }
}